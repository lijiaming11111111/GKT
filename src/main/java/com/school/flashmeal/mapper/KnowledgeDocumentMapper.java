package com.school.flashmeal.mapper;

import com.school.flashmeal.entity.KnowledgeDocument;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface KnowledgeDocumentMapper {

    @Insert("INSERT INTO knowledge_document(kb_id, title, file_name, object_key, file_type, file_size, " +
            "status, chunk_count, uploader_id, create_time, update_time) " +
            "VALUES (#{kbId}, #{title}, #{fileName}, #{objectKey}, #{fileType}, #{fileSize}, " +
            "#{status}, #{chunkCount}, #{uploaderId}, #{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(KnowledgeDocument document);

    @Select("SELECT id, kb_id, title, file_name, object_key, file_type, file_size, status, " +
            "chunk_count, error_msg, uploader_id, create_time, update_time " +
            "FROM knowledge_document WHERE id = #{id}")
    KnowledgeDocument selectById(Long id);

    @Select("SELECT id, kb_id, title, file_name, object_key, file_type, file_size, status, " +
            "chunk_count, error_msg, uploader_id, create_time, update_time " +
            "FROM knowledge_document WHERE kb_id = #{kbId} ORDER BY id DESC")
    List<KnowledgeDocument> selectByKbId(Long kbId);

    @Update("UPDATE knowledge_document SET status = #{status}, error_msg = #{errorMsg,jdbcType=VARCHAR}, " +
            "update_time = #{updateTime} WHERE id = #{id}")
    void updateStatus(@Param("id") Long id,
                      @Param("status") Integer status,
                      @Param("errorMsg") String errorMsg,
                      @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE knowledge_document SET status = 1, chunk_count = #{chunkCount}, " +
            "error_msg = NULL, update_time = #{updateTime} WHERE id = #{id}")
    void markReady(@Param("id") Long id,
                   @Param("chunkCount") Integer chunkCount,
                   @Param("updateTime") LocalDateTime updateTime);

    @Delete("DELETE FROM knowledge_document WHERE id = #{id}")
    void deleteById(Long id);
}
