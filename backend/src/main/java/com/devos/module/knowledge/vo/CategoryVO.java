package com.devos.module.knowledge.vo;

import com.devos.module.knowledge.entity.KnowledgeCategory;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** API-19 分类树节点（含本分类条目数）。 */
@Data
public class CategoryVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long parentId;
    private String name;
    private Integer sortNo;
    /** 本分类下未删除的条目数（不含子分类） */
    private long count;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<CategoryVO> children = new ArrayList<>();

    public static CategoryVO from(KnowledgeCategory category) {
        CategoryVO vo = new CategoryVO();
        vo.id = category.getId();
        vo.parentId = category.getParentId();
        vo.name = category.getName();
        vo.sortNo = category.getSortNo();
        vo.createdAt = category.getCreatedAt();
        vo.updatedAt = category.getUpdatedAt();
        return vo;
    }
}
