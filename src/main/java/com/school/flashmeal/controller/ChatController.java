package com.school.flashmeal.controller;

import com.school.flashmeal.common.Result;
import com.school.flashmeal.dto.chat.ChatDTO;
import com.school.flashmeal.service.ChatService;
import com.school.flashmeal.vo.Chat.ChatMessageVO;
import com.school.flashmeal.vo.Chat.ChatVO;
import com.school.flashmeal.vo.Chat.ConversationVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/ai")
@Tag(name = "ai对话", description = "AI 对话及历史会话查看")
public class ChatController {

    @Autowired
    private ChatService chatService;

    @PostMapping("/chat")
    @Operation(summary = "发送消息", description = "不传 id 新建会话；传已有 id 继续同一会话（带上下文记忆）")
    public Result<ChatVO> chat(@RequestBody @Valid ChatDTO chatDTO){
        return Result.success("对话成功",chatService.chat(chatDTO));
    }

    @GetMapping("/conversations")
    @Operation(summary = "查看历史会话列表", description = "返回当前登录用户的全部历史会话，按最近对话时间倒序")
    public Result<List<ConversationVO>> listConversations() {
        return Result.success(chatService.listConversations());
    }

    @GetMapping("/conversations/{id}/messages")
    @Operation(summary = "查看会话消息记录", description = "返回指定会话的上下文消息，只能查看自己的会话")
    public Result<List<ChatMessageVO>> listMessages(
            @Parameter(description = "会话ID") @PathVariable String id) {
        return Result.success(chatService.listMessages(id));
    }
}
