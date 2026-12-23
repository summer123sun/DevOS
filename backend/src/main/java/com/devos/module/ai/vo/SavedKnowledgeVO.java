package com.devos.module.ai.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class SavedKnowledgeVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String title;
    private Integer status;
    private Integer sourceType;
}
