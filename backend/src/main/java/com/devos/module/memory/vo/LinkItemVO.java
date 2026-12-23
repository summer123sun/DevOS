package com.devos.module.memory.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 资源详情页展示的关联条目：包含方向与对方资源的标题、类型、路由。
 */
@Data
public class LinkItemVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String relation;
    /** src：当前资源是关联的源；dst：当前资源是关联的目标 */
    private String direction;
    private Integer counterpartType;
    private String counterpartTypeName;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long counterpartId;
    private String counterpartTitle;
    private String counterpartRoute;
    private LocalDateTime createdAt;
}
