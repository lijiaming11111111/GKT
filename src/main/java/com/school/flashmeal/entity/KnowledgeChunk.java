package com.school.flashmeal.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识库文本块。
 * 对应表 knowledge_chunk，记录文档切分后的每一段文本，方便排查检索结果来源。
 * 向量数据本身存在 Redis（Redis Stack）中。
 */
@Data
public class KnowledgeChunk {

    private Long id;

    private Long kbId;

    private Long documentId;

    /** 在文档内的块序号，从 0 开始 */
    private Integer chunkIndex;

    private String content;

    /** 文本块的 token 数（用于估算和展示） */
    private Integer tokenCount;

    /** 冗余的元数据 JSON（kbId/docId/chunkIndex/title） */
    private String metadata;

    private LocalDateTime createTime;
}
