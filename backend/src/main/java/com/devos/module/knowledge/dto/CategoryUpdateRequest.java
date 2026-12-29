package com.devos.module.knowledge.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/** G-07 修改分类：字段不传表示不修改；parentId 传 0 表示移到顶级。 */
@Data
public class CategoryUpdateRequest {

    @Size(max = 50, message = "分类名称不能超过 50 字")
    private String name;

    private Long parentId;

    private Integer sortNo;
}
