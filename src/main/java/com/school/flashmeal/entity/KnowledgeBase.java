package com.school.flashmeal.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识库。
 * 对应表 knowledge_base，每个用户可以有多个知识库，文档挂在知识库下。
 */
@Data
public class KnowledgeBase {

    /** 知识库状态：正常可用 */
    public static final int STATUS_NORMAL = 1;

    @Schema(description = "知识库ID")
    private Long id;

    @Schema(description = "知识库名称")
    private String name;

    @Schema(description = "知识库简介")
    private String description;

    /** 创建者（当前登录用户）ID */
    @Schema(description = "创建者ID")
    private Long ownerId;

    @Schema(description = "知识库状态")
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
