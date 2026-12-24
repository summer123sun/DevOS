package com.devos.module.knowledge.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

/** 简明对象（分类 / 标签 / 项目），color 为空时不输出。 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NamedVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String name;
    private String color;

    public static NamedVO of(Long id, String name) {
        return of(id, name, null);
    }

    public static NamedVO of(Long id, String name, String color) {
        NamedVO vo = new NamedVO();
        vo.id = id;
        vo.name = name;
        vo.color = color;
        return vo;
    }
}
