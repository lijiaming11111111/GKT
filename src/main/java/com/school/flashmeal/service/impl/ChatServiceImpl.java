package com.school.flashmeal.service.impl;

import com.school.flashmeal.agent.guard.AiChatGuard;
import com.school.flashmeal.agent.handlers.ChatHandler;
import com.school.flashmeal.agent.memory.ConversationOwnerStore;
import com.school.flashmeal.agent.memory.RedisChatMemoryRepository;
import com.school.flashmeal.common.BusinessException;
import com.school.flashmeal.common.RedisKeyConstants;
import com.school.flashmeal.common.UnauthorizedException;
import com.school.flashmeal.config.AiProperties;
import com.school.flashmeal.context.BaseContext;
import com.school.flashmeal.dto.chat.ChatDTO;
import com.school.flashmeal.service.ChatService;
import com.school.flashmeal.vo.Chat.ChatMessageVO;
import com.school.flashmeal.vo.Chat.ChatVO;
import com.school.flashmeal.vo.Chat.ConversationVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Slf4j
@Service
public class ChatServiceImpl implements ChatService {

    private static final int TITLE_MAX_LENGTH = 30;
    private static final int LAST_MESSAGE_MAX_LENGTH = 50;

    @Autowired
    private ChatHandler chatHandler;

    @Autowired
    private ConversationOwnerStore conversationOwnerStore;

    @Autowired
    private RedisChatMemoryRepository chatMemoryRepository;

    @Autowired
    private AiChatGuard aiChatGuard;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private AiProperties aiProperties;

    @Override
    public ChatVO chat(ChatDTO chatDTO) {
        // 当前登录用户由 JwtInterceptor 放进 BaseContext
        Integer userId = BaseContext.getCurrentUserId();
        if (userId == null) {
            throw new UnauthorizedException("未登录");
        }

        // 身份、消息长度、限流都在调用模型之前完成
        aiChatGuard.check(userId, chatDTO);

        if (chatDTO.getId() == null || chatDTO.getId().isBlank()) {
            // 没有会话 id 才生成；同时记录“这个会话属于谁”
            chatDTO.setId(UUID.randomUUID().toString());
            conversationOwnerStore.bindOwner(chatDTO.getId(), userId);
        } else {
            // 已有 id 表示继续同一轮对话，先确认是本人
            conversationOwnerStore.verifyOwner(chatDTO.getId(), userId);
        }

        long start = System.currentTimeMillis();
        String answer;
        try {
            // handle 的返回值就是 AI 的回答；userId 会通过 ToolContext 传给下单工具
            answer = chatHandler.handle(chatDTO.getId(), chatDTO.getMessage(), userId);
        } catch (BusinessException e) {
            // 业务失败（会话不存在、工具明确拒绝等）原样返回，不包装成“系统异常”
            log.info("AI 对话业务失败: userId={}, conversationId={}, elapsedMs={}, message={}",
                    userId, chatDTO.getId(), System.currentTimeMillis() - start, e.getMessage());
            throw e;
        } catch (Exception e) {
            // 模型超时、网络错误、Redis/序列化异常等：记录完整堆栈，对外只给友好提示
            log.error("AI 对话异常: userId={}, conversationId={}, elapsedMs={}",
                    userId, chatDTO.getId(), System.currentTimeMillis() - start, e);
            throw new BusinessException("AI 服务暂时不可用，请稍后再试");
        }

        if (answer == null || answer.isBlank()) {
            log.warn("AI 返回空内容: userId={}, conversationId={}, elapsedMs={}",
                    userId, chatDTO.getId(), System.currentTimeMillis() - start);
            throw new BusinessException("AI 没有返回有效内容，请稍后再试");
        }

        log.info("AI 对话完成: userId={}, conversationId={}, elapsedMs={}, answerLength={}",
                userId, chatDTO.getId(), System.currentTimeMillis() - start, answer.length());

        // 记录到用户会话列表（失败不影响对话结果，历史会话仍可通过归属 key 扫描到）
        touchConversationList(userId, chatDTO.getId());

        ChatVO chatVO = new ChatVO();
        chatVO.setId(chatDTO.getId());
        chatVO.setAnswer(answer);
        return chatVO;
    }

    @Override
    public List<ConversationVO> listConversations() {
        // 判断是否登录取出当前用户ID
        Integer userId = requireUserId();
        // 先按 ZSet 顺序取出有新索引的会话及最近对话时间
        Map<String, Double> conversationScores = new LinkedHashMap<>();
        Set<ZSetOperations.TypedTuple<String>> tuples = stringRedisTemplate.opsForZSet()
                .reverseRangeWithScores(RedisKeyConstants.AI_CONV_LIST + userId, 0, -1);
        if (tuples != null) {
            for (ZSetOperations.TypedTuple<String> tuple : tuples) {
                if (tuple.getValue() != null) {
                    conversationScores.put(tuple.getValue(), tuple.getScore());
                }
            }
        }
        // 兼容加会话列表索引之前创建的旧会话：扫描归属 key 补进来
        Set<String> ownerKeys = stringRedisTemplate.keys(RedisKeyConstants.AI_CONV_OWNER + "*");
        if (ownerKeys != null) {
            for (String ownerKey : ownerKeys) {
                String owner = stringRedisTemplate.opsForValue().get(ownerKey);
                if (!String.valueOf(userId).equals(owner)) {
                    continue;
                }
                String conversationId = ownerKey.substring(RedisKeyConstants.AI_CONV_OWNER.length());
                conversationScores.putIfAbsent(conversationId, 0D);
            }
        }

        List<ConversationVO> result = new ArrayList<>();
        for (Map.Entry<String, Double> entry : conversationScores.entrySet()) {
            String conversationId = entry.getKey();
            // 再核对一次归属，避免脏数据串到别的用户
            String owner = stringRedisTemplate.opsForValue()
                    .get(RedisKeyConstants.AI_CONV_OWNER + conversationId);
            if (!String.valueOf(userId).equals(owner)) {
                continue;
            }
            List<Message> messages = visibleMessages(conversationId);
            if (messages.isEmpty()) {
                continue;
            }

            ConversationVO vo = new ConversationVO();
            vo.setId(conversationId);
            vo.setTitle(buildTitle(messages));
            vo.setMessageCount(messages.size());
            vo.setLastMessage(summarize(messages.get(messages.size() - 1).getText(), LAST_MESSAGE_MAX_LENGTH));
            Double score = entry.getValue();
            if (score != null && score > 0) {
                vo.setUpdateTime(LocalDateTime.ofInstant(
                        Instant.ofEpochMilli(score.longValue()), ZoneId.systemDefault()));
            }
            result.add(vo);
        }
        // 最近聊过的排前面；旧会话没有时间，排在最后
        result.sort(Comparator.comparing(
                ConversationVO::getUpdateTime, Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    @Override
    public List<ChatMessageVO> listMessages(String conversationId) {
        Integer userId = requireUserId();
        if (conversationId == null || conversationId.isBlank()) {
            throw new BusinessException("会话ID不能为空");
        }
        // 非本人会话直接拒绝，与续聊使用同一套归属校验
        conversationOwnerStore.verifyOwner(conversationId, userId);
        return visibleMessages(conversationId).stream()
                .map(message -> {
                    ChatMessageVO vo = new ChatMessageVO();
                    vo.setRole(message.getMessageType() == MessageType.USER ? "user" : "assistant");
                    vo.setContent(message.getText());
                    return vo;
                })
                .toList();
    }

    /** 每次对话成功后刷新用户会话列表的顺序和时间，并顺延过期时间 */
    private void touchConversationList(Integer userId, String conversationId) {
        try {
            String key = RedisKeyConstants.AI_CONV_LIST + userId;
            stringRedisTemplate.opsForZSet().add(key, conversationId, System.currentTimeMillis());
            stringRedisTemplate.expire(key, Duration.ofDays(aiProperties.conversationTtlDays()));
        } catch (Exception e) {
            log.warn("更新用户会话列表失败: userId={}, conversationId={}", userId, conversationId, e);
        }
    }

    private List<Message> visibleMessages(String conversationId) {
        return chatMemoryRepository.findByConversationId(conversationId).stream()
                .filter(message -> message != null
                        && message.getText() != null
                        && !message.getText().isBlank()
                        && (message.getMessageType() == MessageType.USER
                        || message.getMessageType() == MessageType.ASSISTANT))
                .toList();
    }

    private String buildTitle(List<Message> messages) {
        return messages.stream()
                .filter(message -> message.getMessageType() == MessageType.USER)
                .findFirst()
                .map(message -> summarize(message.getText(), TITLE_MAX_LENGTH))
                .orElse("新对话");
    }

    /** 压平换行和多余空白，超长时截断并加省略号 */
    private String summarize(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        String normalized = text.replaceAll("\\s+", " ").trim();
        return normalized.length() <= maxLength
                ? normalized
                : normalized.substring(0, maxLength) + "…";
    }

    private Integer requireUserId() {
        Integer userId = BaseContext.getCurrentUserId();
        if (userId == null) {
            throw new UnauthorizedException("未登录");
        }
        return userId;
    }
}
