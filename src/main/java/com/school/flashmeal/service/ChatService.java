package com.school.flashmeal.service;

import com.school.flashmeal.dto.chat.ChatDTO;
import com.school.flashmeal.vo.Chat.ChatMessageVO;
import com.school.flashmeal.vo.Chat.ChatVO;
import com.school.flashmeal.vo.Chat.ConversationVO;

import java.util.List;

public interface ChatService {

    ChatVO chat(ChatDTO chatDTO);

    /** 查询当前用户的历史会话列表，按最近对话时间倒序 */
    List<ConversationVO> listConversations();

    /** 查询某个会话的全部消息记录（用于查看对话上下文） */
    List<ChatMessageVO> listMessages(String conversationId);
}
