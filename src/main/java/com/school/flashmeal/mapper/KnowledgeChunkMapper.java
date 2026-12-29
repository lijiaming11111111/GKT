package com.school.flashmeal.mapper;

import com.school.flashmeal.entity.KnowledgeChunk;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface KnowledgeChunkMapper {

    @Insert("""
            <script>
            INSERT INTO knowledge_chunk(kb_id, document_id, chunk_index, content, token_count, metadata, create_time)
            VALUES
            <foreach collection="chunks" item="chunk" separator=",">
                (#{chunk.kbId}, #{chunk.documentId}, #{chunk.chunkIndex}, #{chunk.content},
                 #{chunk.tokenCount}, #{chunk.metadata}, #{chunk.createTime})
            </foreach>
            </script>
            """)
    void batchInsert(@Param("chunks") List<KnowledgeChunk> chunks);

    @Select("SELECT id, kb_id, document_id, chunk_index, content, token_count, metadata, create_time " +
            "FROM knowledge_chunk WHERE document_id = #{documentId} ORDER BY chunk_index")
    List<KnowledgeChunk> selectByDocumentId(Long documentId);

    @Delete("DELETE FROM knowledge_chunk WHERE document_id = #{documentId}")
    void deleteByDocumentId(Long documentId);
}
