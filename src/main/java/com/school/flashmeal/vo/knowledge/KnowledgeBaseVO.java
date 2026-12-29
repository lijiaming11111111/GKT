package com.school.flashmeal.vo.knowledge;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KnowledgeBaseVO {

    private Long id;

    private String name;

    private String description;

    private Long ownerId;

    private Integer status;

    /** 知识库下的文档数量 */
    private Long documentCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
