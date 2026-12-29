package com.school.flashmeal.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识库文档。
 * 对应表 knowledge_document，记录原始文件在 MinIO 中的位置以及解析入库状态。
 */
@Data
public class KnowledgeDocument {

    /** 处理中：文件已上传，正在解析、切块、向量化 */
    public static final int STATUS_PROCESSING = 0;

    /** 可用：已成功解析并写入向量库 */
    public static final int STATUS_READY = 1;

    /** 失败：解析或向量化失败，可查看 errorMsg 后重新索引 */
    public static final int STATUS_FAILED = 2;

    private Long id;

    private Long kbId;

    private String title;

    private String fileName;

    /** MinIO 对象名，用于重新索引时再次读取原文件 */
    private String objectKey;

    /** 文件扩展名，如 md、pdf、docx */
    private String fileType;

    private Long fileSize;

    private Integer status;

    /** 切分后的文本块数量 */
    private Integer chunkCount;

    /** 失败原因，成功时为空 */
    private String errorMsg;

    private Long uploaderId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
