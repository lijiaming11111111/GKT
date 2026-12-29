package com.school.flashmeal.vo.knowledge;

import lombok.Data;

@Data
public class KnowledgeSearchVO {

    private Long documentId;

    private String title;

    private Integer chunkIndex;

    private String content;

    /** 向量相似度得分，越大越相关 */
    private Double score;
}
