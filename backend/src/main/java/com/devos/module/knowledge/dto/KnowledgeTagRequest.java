package com.devos.module.knowledge.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/** API-20 维护条目标签：tagIds 为全量替换，空数组表示清空。 */
@Data
public class KnowledgeTagRequest {

    @NotNull(message = "缺少 tagIds")
    private List<Long> tagIds;
}
