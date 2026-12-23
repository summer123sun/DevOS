package com.devos.module.ai.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class ReferenceVO {

    /** project / knowledge / snippet / bug */
    private String sourceType;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long sourceId;
    private String title;
    private String snippet;
    private String route;

    public ReferenceVO() {
    }

    public ReferenceVO(String sourceType, Long sourceId, String title, String snippet, String route) {
        this.sourceType = sourceType;
        this.sourceId = sourceId;
        this.title = title;
        this.snippet = snippet;
        this.route = route;
    }
}
