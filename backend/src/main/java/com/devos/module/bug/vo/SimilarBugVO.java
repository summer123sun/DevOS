package com.devos.module.bug.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

/** API-28 相似历史问题推荐项（前 5 条）。 */
@Data
public class SimilarBugVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String title;
    private String environment;
    private String errorMessage;
    private Integer status;
    private String route;
    private Double score;
    private LocalDateTime updatedAt;
}
