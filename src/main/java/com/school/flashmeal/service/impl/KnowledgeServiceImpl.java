package com.school.flashmeal.service.impl;

import com.school.flashmeal.agent.rag.KnowledgeIngestionService;
import com.school.flashmeal.common.BusinessException;
import com.school.flashmeal.common.UnauthorizedException;
import com.school.flashmeal.config.MinioProperties;
import com.school.flashmeal.config.RagProperties;
import com.school.flashmeal.context.BaseContext;
import com.school.flashmeal.dto.knowledge.CreateKnowledgeBaseDTO;
import com.school.flashmeal.entity.KnowledgeBase;
import com.school.flashmeal.entity.KnowledgeDocument;
import com.school.flashmeal.mapper.KnowledgeBaseMapper;
import com.school.flashmeal.mapper.KnowledgeChunkMapper;
import com.school.flashmeal.mapper.KnowledgeDocumentMapper;
import com.school.flashmeal.service.FileStorageService;
import com.school.flashmeal.service.KnowledgeService;
import com.school.flashmeal.vo.knowledge.KnowledgeBaseVO;
import com.school.flashmeal.vo.knowledge.KnowledgeDocumentVO;
import com.school.flashmeal.vo.knowledge.KnowledgeSearchVO;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.errors.MinioException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeServiceImpl implements KnowledgeService {

    /** 允许上传的知识文档扩展名 */
    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("md", "markdown", "txt", "pdf", "doc", "docx", "html", "htm");

    /** 单个知识文档最大 5MB */
    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;

    private static final int MAX_TOP_K = 20;

    private final KnowledgeBaseMapper baseMapper;
    private final KnowledgeDocumentMapper documentMapper;
    private final KnowledgeChunkMapper chunkMapper;
    private final KnowledgeIngestionService ingestionService;
    private final VectorStore vectorStore;
    private final FileStorageService fileStorageService;
    private final MinioClient minioClient;
    private final MinioProperties minioProperties;
    private final RagProperties ragProperties;

    @Override
    public KnowledgeBaseVO createBase(CreateKnowledgeBaseDTO createKnowledgeBaseDTO) {
        long userId = currentUserId();
        LocalDateTime now = LocalDateTime.now();

        KnowledgeBase base = new KnowledgeBase();
        base.setName(createKnowledgeBaseDTO.getName().trim());
        base.setDescription(createKnowledgeBaseDTO.getDescription());
        base.setOwnerId(userId);
        base.setStatus(KnowledgeBase.STATUS_NORMAL);
        base.setCreateTime(now);
        base.setUpdateTime(now);
        baseMapper.insert(base);

        KnowledgeBaseVO vo = new KnowledgeBaseVO();
        BeanUtils.copyProperties(base, vo);
        vo.setDocumentCount(0L);
        return vo;
    }

    @Override
    public List<KnowledgeBaseVO> listBases() {
        return baseMapper.listByOwner(currentUserId());
    }

    @Override
    public KnowledgeDocumentVO uploadDocument(Long kbId, String title, MultipartFile file) {
        long userId = currentUserId();
        //  验证知识库权限
        requireOwnedBase(kbId, userId);

        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文档");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException("文档大小不能超过 5MB");
        }
        //  纯文件名
        String fileName = cleanFileName(file.getOriginalFilename());

        if (!StringUtils.hasText(fileName)) {
            throw new BusinessException("文件名不能为空");
        }
        String ext = extensionOf(fileName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException("不支持的文档类型，仅支持 md/txt/pdf/doc/docx/html");
        }

        // 知识文档使用独立的 MinIO 前缀，不复用图片上传的校验和目录
        String objectKey = "knowledge/" + kbId + "/" + LocalDate.now() + "/"
                + UUID.randomUUID() + "." + ext;

        String extension = switch (ext) {
            case "md", "markdown" -> "text/markdown";
            case "txt" -> "text/plain";
            case "pdf" -> "application/pdf";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "html", "htm" -> "text/html";
            default -> "application/octet-stream";
        };

        //  上传Minio
        try (InputStream in = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(minioProperties.bucket())
                    .object(objectKey)
                    .stream(in, file.getSize(), -1)
                    .contentType(extension)
                    .build());
        } catch (MinioException | IOException | InvalidKeyException | NoSuchAlgorithmException e) {
            log.error("知识文档上传 MinIO 失败 bucket={}, object={}", minioProperties.bucket(), objectKey, e);
            throw new BusinessException("文档上传失败，请稍后重试");
        }

        LocalDateTime now = LocalDateTime.now();
        KnowledgeDocument document = new KnowledgeDocument();
        document.setKbId(kbId);
        document.setTitle(StringUtils.hasText(title) ? title.trim() : stripExtension(fileName));
        document.setFileName(fileName);
        document.setObjectKey(objectKey);
        document.setFileType(ext);
        document.setFileSize(file.getSize());
        document.setStatus(KnowledgeDocument.STATUS_PROCESSING);
        document.setChunkCount(0);
        document.setUploaderId(userId);
        document.setCreateTime(now);
        document.setUpdateTime(now);
        documentMapper.insert(document);

        // 第一版采用同步解析：接口返回时文档已经是“可用”或“失败”状态
        ingestionService.ingest(document);
        return getDocument(document.getId());
    }

    @Override
    public KnowledgeDocumentVO getDocument(Long id) {
        long userId = currentUserId();
        KnowledgeDocumentVO vo = new KnowledgeDocumentVO();
        // 文档不存在
        KnowledgeDocument document = requireOwnedDocument(id, userId);
        BeanUtils.copyProperties(document, vo);
        return vo;
    }

    @Override
    public boolean deleteDocument(Long id) {
        long userId = currentUserId();
        KnowledgeDocument document = requireOwnedDocument(id, userId);

        try {
            vectorStore.delete(new FilterExpressionBuilder().eq("docId", id).build());
        } catch (Exception e) {
            log.error("删除文档向量失败 docId={}", id, e);
            throw new BusinessException("删除文档向量失败，请稍后重试");
        }
        chunkMapper.deleteByDocumentId(id);
        documentMapper.deleteById(id);
        // MinIO 删除失败只记录日志，不回滚已经删掉的数据，避免用户无法操作
        fileStorageService.delete(document.getObjectKey());
        return true;
    }

    @Override
    public KnowledgeDocumentVO reindexDocument(Long id) {
        long userId = currentUserId();
        //  文档不存在
        KnowledgeDocument document = requireOwnedDocument(id, userId);
        ingestionService.ingest(document);
        return getDocument(id);
    }

    @Override
    public List<KnowledgeSearchVO> search(Long kbId, String query, Integer topK) {
        if (!StringUtils.hasText(query)) {
            throw new BusinessException("检索问题不能为空");
        }
        long userId = currentUserId();
        int limit = topK == null
                ? ragProperties.topK()
                : Math.min(Math.max(topK, 1), MAX_TOP_K);

        SearchRequest.Builder requestBuilder = SearchRequest.builder()
                .query(query.trim())
                .topK(limit)
                .similarityThreshold(ragProperties.similarityThreshold());

        if (kbId != null) {
            // 验证知识库是否存在
            requireOwnedBase(kbId, userId);
            requestBuilder.filterExpression(new FilterExpressionBuilder()
                    .eq("kbId", String.valueOf(kbId))
                    .build());
        } else {
            // 未指定知识库时，只在当前用户自己的知识库范围内检索
            List<KnowledgeBase> bases = baseMapper.selectByOwner(userId);
            if (bases.isEmpty()) {
                return List.of();
            }
            List<Object> kbIds = bases.stream()
                    .map(base -> (Object) String.valueOf(base.getId()))
                    .toList();
            requestBuilder.filterExpression(new FilterExpressionBuilder()
                    .in("kbId", kbIds)
                    .build());
        }

        List<Document> documents = vectorStore.similaritySearch(requestBuilder.build());
        if (documents == null || documents.isEmpty()) {
            return List.of();
        }
        // title 没有建 Redis 索引字段，检索结果不会带回来，这里按文档 ID 回查数据库标题
        Map<Long, String> titleCache = new HashMap<>();
        return documents.stream().map(document -> toSearchVO(document, titleCache)).toList();
    }

    private KnowledgeSearchVO toSearchVO(Document document, Map<Long, String> titleCache) {
        Map<String, Object> metadata = document.getMetadata();
        KnowledgeSearchVO vo = new KnowledgeSearchVO();
        vo.setContent(document.getText());
        vo.setScore(document.getScore());
        Long documentId = toLong(metadata.get("docId"));
        vo.setDocumentId(documentId);
        vo.setChunkIndex(toInteger(metadata.get("chunkIndex")));
        if (documentId != null) {
            vo.setTitle(titleCache.computeIfAbsent(documentId, id -> {
                KnowledgeDocument knowledgeDocument = documentMapper.selectById(id);
                return knowledgeDocument == null ? null : knowledgeDocument.getTitle();
            }));
        }
        if (vo.getTitle() == null && metadata.get("title") != null) {
            vo.setTitle(String.valueOf(metadata.get("title")));
        }
        return vo;
    }

    private KnowledgeBase requireOwnedBase(Long kbId, long userId) {
        KnowledgeBase base = baseMapper.selectById(kbId);
        if (base == null) {
            throw new BusinessException("知识库不存在");
        }
        if (base.getOwnerId() == null || base.getOwnerId() != userId) {
            throw new BusinessException("无权访问该知识库");
        }
        return base;
    }

    private KnowledgeDocument requireOwnedDocument(Long documentId, long userId) {
        KnowledgeDocument document = documentMapper.selectById(documentId);
        if (document == null) {
            throw new BusinessException("文档不存在");
        }
        //验证知识库权限
        requireOwnedBase(document.getKbId(), userId);
        return document;
    }

    private long currentUserId() {
        Integer userId = BaseContext.getCurrentUserId();
        if (userId == null) {
            throw new UnauthorizedException("未登录");
        }
        return userId.longValue();
    }

    private String cleanFileName(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        String name = originalFilename.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        return slash >= 0 ? name.substring(slash + 1) : name;
    }

    private String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String stripExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer toInteger(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Integer.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
