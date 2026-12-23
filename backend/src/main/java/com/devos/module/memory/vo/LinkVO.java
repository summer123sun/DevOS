package com.devos.module.memory.vo;

import com.devos.module.memory.entity.MemoryLink;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class LinkVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private Integer srcType;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long srcId;
    private Integer dstType;
    @JsonSerialize(using = ToStringSerializer.class)
    private Long dstId;
    private String relation;
    private LocalDateTime createdAt;

    public static LinkVO from(MemoryLink link) {
        LinkVO vo = new LinkVO();
        vo.id = link.getId();
        vo.srcType = link.getSrcType();
        vo.srcId = link.getSrcId();
        vo.dstType = link.getDstType();
        vo.dstId = link.getDstId();
        vo.relation = link.getRelation();
        vo.createdAt = link.getCreatedAt();
        return vo;
    }
}
