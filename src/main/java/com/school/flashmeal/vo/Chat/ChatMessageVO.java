package com.school.flashmeal.vo.Chat;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 单条会话消息，供用户查看某个会话的上下文记录。
 */
@Data
public class ChatMessageVO {

    @Schema(description = "消息角色：user 用户说的话 / assistant AI说的话")
    private String role;

    @Schema(description = "消息内容")
    private String content;
}
