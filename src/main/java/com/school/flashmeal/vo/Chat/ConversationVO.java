package com.school.flashmeal.vo.Chat;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话列表项，供用户查看自己的历史会话。
 */
@Data
public class ConversationVO {

    @Schema(description = "会话ID，继续对话时带回 /ai/chat")
    private String id;

    @Schema(description = "会话标题，默认取第一条用户消息的前30个字")
    private String title;

    @Schema(description = "消息总数（用户消息 + AI 回复）")
    private Integer messageCount;

    @Schema(description = "最后一条消息的摘要")
    private String lastMessage;

    @Schema(description = "最近一次对话时间，旧会话可能为空")
    private LocalDateTime updateTime;
}
