package com.school.flashmeal.service;

import com.school.flashmeal.dto.knowledge.CreateKnowledgeBaseDTO;
import com.school.flashmeal.vo.knowledge.KnowledgeBaseVO;
import com.school.flashmeal.vo.knowledge.KnowledgeDocumentVO;
import com.school.flashmeal.vo.knowledge.KnowledgeSearchVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface KnowledgeService {

    /** 创建知识库，归属当前登录用户 */
    KnowledgeBaseVO createBase(CreateKnowledgeBaseDTO createKnowledgeBaseDTO);

    /** 查询当前用户的知识库列表 */
    List<KnowledgeBaseVO> listBases();

    /**
     * 上传文档并同步完成解析、切块、向量化。
     * 解析失败不会抛出异常，而是返回 status=2 的文档记录，方便查看失败原因后重新索引。
     */
    KnowledgeDocumentVO uploadDocument(Long kbId, String title, MultipartFile file);

    /** 查询文档详情 */
    KnowledgeDocumentVO getDocument(Long id);

    /** 删除文档（同时清理数据库块记录、向量和 MinIO 原文件） */
    boolean deleteDocument(Long id);

    /** 重新解析并向量化已有文档 */
    KnowledgeDocumentVO reindexDocument(Long id);

    /** 向量检索调试接口，kbId 为空时在当前用户的全部知识库中检索 */
    List<KnowledgeSearchVO> search(Long kbId, String query, Integer topK);
}
