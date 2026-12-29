package com.school.flashmeal.controller;

import com.school.flashmeal.common.Result;
import com.school.flashmeal.dto.knowledge.CreateKnowledgeBaseDTO;
import com.school.flashmeal.service.KnowledgeService;
import com.school.flashmeal.vo.knowledge.KnowledgeBaseVO;
import com.school.flashmeal.vo.knowledge.KnowledgeDocumentVO;
import com.school.flashmeal.vo.knowledge.KnowledgeSearchVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/knowledge")
@Tag(name = "知识库管理", description = "客户经营助手的知识库与文档管理接口")
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    @PostMapping("/bases")
    @Operation(summary = "创建知识库", description = "为当前用户创建一个新的知识库")
    public Result<KnowledgeBaseVO> createBase(@RequestBody @Valid CreateKnowledgeBaseDTO createKnowledgeBaseDTO) {
        return Result.success(knowledgeService.createBase(createKnowledgeBaseDTO));
    }

    @GetMapping("/bases")
    @Operation(summary = "查询知识库列表", description = "查询当前用户拥有的全部知识库")
    public Result<List<KnowledgeBaseVO>> listBases() {
        return Result.success(knowledgeService.listBases());
    }

    @PostMapping(value = "/bases/{kbId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "上传知识文档", description = "上传 md/txt/pdf/doc/docx/html 文档，同步解析切块并写入向量库；解析失败时文档状态为 2，可查看 errorMsg 后重新索引")
    public Result<KnowledgeDocumentVO> uploadDocument(
            @Parameter(description = "知识库ID") @PathVariable Long kbId,
            @Parameter(description = "文档标题，不传时默认取文件名（不含扩展名）") @RequestParam(required = false) String title,
            @Parameter(description = "文档文件，最大 5MB") @RequestPart("file") MultipartFile file) {
        return Result.success(knowledgeService.uploadDocument(kbId, title, file));
    }

    @GetMapping("/documents/{id}")
    @Operation(summary = "查询文档详情", description = "查看文档状态、切块数量及失败原因")
    public Result<KnowledgeDocumentVO> getDocument(@Parameter(description = "文档ID") @PathVariable Long id) {
        return Result.success(knowledgeService.getDocument(id));
    }

    @DeleteMapping("/documents/{id}")
    @Operation(summary = "删除文档", description = "删除文档及其切块记录、向量数据和原文件")
    public Result<Boolean> deleteDocument(@Parameter(description = "文档ID") @PathVariable Long id) {
        return Result.success(knowledgeService.deleteDocument(id));
    }

    @PostMapping("/documents/{id}/reindex")
    @Operation(summary = "重新索引文档", description = "重新读取原文件并重建切块和向量")
    public Result<KnowledgeDocumentVO> reindexDocument(@Parameter(description = "文档ID") @PathVariable Long id) {
        return Result.success(knowledgeService.reindexDocument(id));
    }

    @GetMapping("/search")
    @Operation(summary = "检索调试", description = "直接调用向量库检索，返回命中的文本块及相似度，用于验证文档是否可被召回")
    public Result<List<KnowledgeSearchVO>> search(
            @Parameter(description = "知识库ID，不传则在当前用户全部知识库中检索") @RequestParam(required = false) Long kbId,
            @Parameter(description = "检索问题") @RequestParam("query") String query,
            @Parameter(description = "返回条数，默认取 flashmeal.rag.top-k") @RequestParam(required = false) Integer topK) {
        return Result.success(knowledgeService.search(kbId, query, topK));
    }
}
