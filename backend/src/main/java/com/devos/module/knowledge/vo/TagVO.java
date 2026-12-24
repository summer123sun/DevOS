package com.devos.module.knowledge.vo;

import com.devos.module.knowledge.entity.Tag;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

/** 标签简明信息（API-40 tags[]、G-08 GET /api/tags）。 */
@Data
public class TagVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String name;
    private String color;
    private LocalDateTime createdAt;

    public static TagVO from(Tag tag) {
        TagVO vo = new TagVO();
        vo.id = tag.getId();
        vo.name = tag.getName();
        vo.color = tag.getColor();
        vo.createdAt = tag.getCreatedAt();
        return vo;
    }
}
