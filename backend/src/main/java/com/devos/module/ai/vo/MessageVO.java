package com.devos.module.ai.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class MessageVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private Integer role;
    private String content;
    private List<ReferenceVO> refs;
    private LocalDateTime createdAt;
}
