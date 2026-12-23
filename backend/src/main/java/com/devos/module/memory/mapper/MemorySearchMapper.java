package com.devos.module.memory.mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 全局检索 SQL（见 resources/mapper/MemorySearchMapper.xml）。
 * 仅用于 memory_item 统一索引；布尔表达式由服务层拼接后参数绑定，不直接拼接原始 SQL。
 */
public interface MemorySearchMapper {

    List<MemorySearchRow> searchByType(@Param("userId") Long userId,
                                       @Param("objType") int objType,
                                       @Param("booleanExpr") String booleanExpr,
                                       @Param("likePattern") String likePattern,
                                       @Param("includeArchived") boolean includeArchived,
                                       @Param("offset") long offset,
                                       @Param("limit") long limit);

    long countByType(@Param("userId") Long userId,
                     @Param("objType") int objType,
                     @Param("booleanExpr") String booleanExpr,
                     @Param("likePattern") String likePattern,
                     @Param("includeArchived") boolean includeArchived);
}
