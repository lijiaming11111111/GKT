package com.school.flashmeal.config;

import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.redis.RedisVectorStore;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.data.redis.autoconfigure.DataRedisProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.RedisClient;

/**
 * RAG 基础设施配置：
 * 1. 自定义 RedisVectorStore，声明 kbId/docId/chunkIndex 元数据字段，供过滤检索和按文档删除使用；
 * 2. 注册简单版 QuestionAnswerAdvisor，对话前自动从向量库召回资料拼进提示词。
 */
@Configuration
@EnableConfigurationProperties(RagProperties.class)
public class RagConfig {

    /**
     * 自定义向量库 Bean，覆盖 Spring AI 的自动装配。
     * <p>
     * 自动装配创建的 RedisVectorStore 没有声明 metadataFields，
     * 导致过滤表达式（例如按 kbId 检索、按 docId 删除）无法使用。
     * 这里直接按 spring.data.redis 配置手动构建 RedisClient，并补上索引字段。
     * 不使用 JedisConnectionFactory 是因为项目引入了 Redisson starter，
     * RedisConnectionFactory 已由 Redisson 接管，不会再有 JedisConnectionFactory。
     */
    @Bean
    public RedisVectorStore vectorStore(DataRedisProperties redisProperties,
                                        EmbeddingModel embeddingModel,
                                        RagProperties properties) {
        DefaultJedisClientConfig.Builder clientConfigBuilder = DefaultJedisClientConfig.builder()
                .ssl(redisProperties.getSsl() != null && redisProperties.getSsl().isEnabled())
                .clientName(redisProperties.getClientName())
                .password(redisProperties.getPassword())
                .database(redisProperties.getDatabase());
        if (StringUtils.hasText(redisProperties.getUsername())) {
            clientConfigBuilder.user(redisProperties.getUsername());
        }
        if (redisProperties.getTimeout() != null) {
            clientConfigBuilder.timeoutMillis((int) redisProperties.getTimeout().toMillis());
        }
        if (redisProperties.getConnectTimeout() != null) {
            clientConfigBuilder.connectionTimeoutMillis((int) redisProperties.getConnectTimeout().toMillis());
        }

        RedisClient jedisClient = RedisClient.builder()
                .hostAndPort(redisProperties.getHost(), redisProperties.getPort())
                .clientConfig(clientConfigBuilder.build())
                .build();

        return RedisVectorStore.builder(jedisClient, embeddingModel)
                .indexName(properties.indexName())
                .prefix(properties.prefix())
                .initializeSchema(true)
                .metadataFields(
                        RedisVectorStore.MetadataField.tag("kbId"),
                        RedisVectorStore.MetadataField.numeric("docId"),
                        RedisVectorStore.MetadataField.numeric("chunkIndex"))
                .build();
    }

    /**
     * 简单版 RAG Advisor：
     * 每次请求先用用户问题去向量库召回 topK 段资料，替换用户消息为「问题 + 参考资料」再交给模型。
     * 提示词里要求模型基于资料回答并注明来源，资料不足时明确说明，避免编造。
     */
    @Bean
    public QuestionAnswerAdvisor questionAnswerAdvisor(VectorStore vectorStore, RagProperties properties) {
        SearchRequest searchRequest = SearchRequest.builder()
                .topK(properties.topK())
                .similarityThreshold(properties.similarityThreshold())
                .build();

        PromptTemplate promptTemplate = new PromptTemplate("""
                {query}

                以下是知识库中检索到的参考资料：
                ---------------------
                {question_answer_context}
                ---------------------
                请结合对话历史和上述参考资料回答用户问题：
                1. 优先使用参考资料中的内容，并在引用时注明来源文档标题；
                2. 如果参考资料中没有相关信息，请明确说明“现有资料未提及”，不要编造；
                3. 回答使用中文，保持简洁准确。
                """);

        return QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(searchRequest)
                .promptTemplate(promptTemplate)
                .build();
    }
}
