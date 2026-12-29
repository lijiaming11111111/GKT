package com.school.flashmeal.mapper;

import com.school.flashmeal.entity.KnowledgeBase;
import com.school.flashmeal.vo.knowledge.KnowledgeBaseVO;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface KnowledgeBaseMapper {

    @Insert("INSERT INTO knowledge_base(name, description, owner_id, status, create_time, update_time) " +
            "VALUES (#{name}, #{description}, #{ownerId}, #{status}, #{createTime}, #{updateTime})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(KnowledgeBase knowledgeBase);

    @Select("SELECT id, name, description, owner_id, status, create_time, update_time " +
            "FROM knowledge_base WHERE id = #{id}")
    KnowledgeBase selectById(Long id);

    /** 查询当前用户的知识库列表，顺便带出每个知识库的文档数量 */
    @Select("""
            SELECT b.id, b.name, b.description, b.owner_id, b.status, b.create_time, b.update_time,
                   (SELECT COUNT(*) FROM knowledge_document d WHERE d.kb_id = b.id) AS document_count
            FROM knowledge_base b
            WHERE b.owner_id = #{ownerId}
            ORDER BY b.id DESC
            """)
    List<KnowledgeBaseVO> listByOwner(@Param("ownerId") Long ownerId);

    /** 查询当前用户的全部知识库（用于在未指定 kbId 时限定检索范围） */
    @Select("SELECT id, name, description, owner_id, status, create_time, update_time " +
            "FROM knowledge_base WHERE owner_id = #{ownerId} ORDER BY id DESC")
    List<KnowledgeBase> selectByOwner(@Param("ownerId") Long ownerId);
}
