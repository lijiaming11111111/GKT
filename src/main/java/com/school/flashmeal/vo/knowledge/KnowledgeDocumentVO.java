package com.school.flashmeal.vo.knowledge;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KnowledgeDocumentVO {

    private Long id;

    private Long kbId;

    private String title;

    private String fileName;

    private String fileType;

    private Long fileSize;

    /** 0 处理中 / 1 可用 / 2 失败 */
    private Integer status;

    private Integer chunkCount;

    private String errorMsg;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
