package com.school.flashmeal.agent.rag;

import com.knuddels.jtokkit.Encodings;
import com.knuddels.jtokkit.api.Encoding;
import com.knuddels.jtokkit.api.EncodingType;
import com.school.flashmeal.common.BusinessException;
import com.school.flashmeal.config.RagProperties;
import com.school.flashmeal.entity.KnowledgeChunk;
import com.school.flashmeal.entity.KnowledgeDocument;
import com.school.flashmeal.mapper.KnowledgeChunkMapper;
import com.school.flashmeal.mapper.KnowledgeDocumentMapper;
import com.school.flashmeal.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 知识文档入库：读取 MinIO 原文件 -> Tika 解析文本 -> 切块 -> 写 MySQL 块记录 -> 写 Redis 向量库。
 * <p>
 * 所有异常都转成文档的“失败”状态并记录 errorMsg，不向调用方抛出，
 * 这样上传接口仍能返回文档记录，用户可以查看失败原因后重新索引。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeIngestionService {

    private static final int MAX_ERROR_MESSAGE_LENGTH = 500;

    /** 用于统计文本块 token 数，与 TokenTextSplitter 默认编码保持一致 */
    private static final Encoding TOKEN_ENCODING =
            Encodings.newDefaultEncodingRegistry().getEncoding(EncodingType.CL100K_BASE);

    private final VectorStore vectorStore;
    private final KnowledgeChunkMapper chunkMapper;
    private final KnowledgeDocumentMapper documentMapper;
    private final FileStorageService fileStorageService;
    private final RagProperties ragProperties;
    private final ObjectMapper objectMapper;

    public void ingest(KnowledgeDocument document) {
        Long docId = document.getId();
        try {
            documentMapper.updateStatus(docId, KnowledgeDocument.STATUS_PROCESSING, null, LocalDateTime.now());
            // 重新索引时先清掉旧块和旧向量，避免重复数据
            clearOldData(docId);

            byte[] bytes;
            try (InputStream in = fileStorageService.open(document.getObjectKey())) {
                bytes = in.readAllBytes();
            }
            if (bytes.length == 0) {
                throw new BusinessException("原文件内容为空");
            }

            // Tika 根据文件名后缀选择解析器，所以这里必须保留原始文件名
            ByteArrayResource resource = new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return document.getFileName();
                }
            };
            List<Document> rawDocuments = new TikaDocumentReader(resource).read();

            TokenTextSplitter splitter = TokenTextSplitter.builder()
                    .withChunkSize(ragProperties.chunkSize())
                    .withMinChunkSizeChars(ragProperties.minChunkSizeChars())
                    .withMinChunkLengthToEmbed(ragProperties.minChunkLengthToEmbed())
                    .withMaxNumChunks(ragProperties.maxNumChunks())
                    .withKeepSeparator(true)
                    .build();
            List<String> texts = splitter.apply(rawDocuments).stream()
                    .map(Document::getText)
                    .filter(text -> text != null && !text.isBlank())
                    .map(String::trim)
                    .toList();
            if (texts.isEmpty()) {
                throw new BusinessException("未能从文档中解析出有效文本");
            }

            String title = document.getTitle() == null || document.getTitle().isBlank()
                    ? document.getFileName()
                    : document.getTitle();
            LocalDateTime now = LocalDateTime.now();
            List<KnowledgeChunk> chunks = new ArrayList<>(texts.size());
            List<Document> vectorDocuments = new ArrayList<>(texts.size());
            for (int i = 0; i < texts.size(); i++) {
                String text = texts.get(i);
                int tokenCount = TOKEN_ENCODING.countTokens(text);

                Map<String, Object> metadata = new LinkedHashMap<>();
                // kbId 用字符串存成 Redis TAG 字段，过滤表达式里按字符串比较
                metadata.put("kbId", String.valueOf(document.getKbId()));
                metadata.put("docId", docId);
                metadata.put("chunkIndex", i);
                metadata.put("title", title);

                KnowledgeChunk chunk = new KnowledgeChunk();
                chunk.setKbId(document.getKbId());
                chunk.setDocumentId(docId);
                chunk.setChunkIndex(i);
                chunk.setContent(text);
                chunk.setTokenCount(tokenCount);
                chunk.setMetadata(objectMapper.writeValueAsString(metadata));
                chunk.setCreateTime(now);
                chunks.add(chunk);

                vectorDocuments.add(Document.builder()
                        .id(vectorId(docId, i))
                        .text(text)
                        .metadata(metadata)
                        .build());
            }

            chunkMapper.batchInsert(chunks);
            vectorStore.add(vectorDocuments);
            documentMapper.markReady(docId, texts.size(), LocalDateTime.now());
            log.info("知识文档入库成功 docId={}, kbId={}, chunks={}", docId, document.getKbId(), texts.size());
        } catch (Exception e) {
            log.error("知识文档入库失败 docId={}, kbId={}", docId, document.getKbId(), e);
            cleanupQuietly(docId);
            documentMapper.updateStatus(docId, KnowledgeDocument.STATUS_FAILED,
                    truncateError(e), LocalDateTime.now());
        }
    }

    private void clearOldData(Long docId) {
        chunkMapper.deleteByDocumentId(docId);
        vectorStore.delete(new FilterExpressionBuilder().eq("docId", docId).build());
    }

    /** 解析或向量化中途失败时，尽量把已经写入的块和向量清掉，避免留下脏数据 */
    private void cleanupQuietly(Long docId) {
        try {
            chunkMapper.deleteByDocumentId(docId);
        } catch (Exception e) {
            log.warn("清理知识块失败 docId={}", docId, e);
        }
        try {
            vectorStore.delete(new FilterExpressionBuilder().eq("docId", docId).build());
        } catch (Exception e) {
            log.warn("清理向量失败 docId={}", docId, e);
        }
    }

    private String truncateError(Exception e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) {
            message = e.getClass().getSimpleName();
        }
        return message.length() <= MAX_ERROR_MESSAGE_LENGTH
                ? message
                : message.substring(0, MAX_ERROR_MESSAGE_LENGTH);
    }

    /** 向量文档 ID 固定为 doc-<docId>-chunk-<index>，便于定位和幂等覆盖 */
    public static String vectorId(Long docId, int chunkIndex) {
        return "doc-" + docId + "-chunk-" + chunkIndex;
    }
}
