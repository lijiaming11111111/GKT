package com.school.flashmeal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * RAG 相关配置，对应 application.yml 中的 flashmeal.rag。
 */
@ConfigurationProperties(prefix = "flashmeal.rag")
public record RagProperties(
        @DefaultValue("4") int topK,
        @DefaultValue("0.5") double similarityThreshold,
        @DefaultValue("flashmeal-knowledge") String indexName,
        @DefaultValue("flashmeal:rag:") String prefix,
        @DefaultValue("800") int chunkSize,
        @DefaultValue("350") int minChunkSizeChars,
        @DefaultValue("5") int minChunkLengthToEmbed,
        @DefaultValue("10000") int maxNumChunks) {
}
