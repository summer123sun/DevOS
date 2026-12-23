package com.devos.module.ai.vo;

import com.devos.module.ai.entity.AiConversation;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ConversationVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String title;
    private String model;
    private Integer messageCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ConversationVO from(AiConversation c) {
        ConversationVO vo = new ConversationVO();
        vo.id = c.getId();
        vo.title = c.getTitle();
        vo.model = c.getModel();
        vo.messageCount = c.getMessageCount();
        vo.createdAt = c.getCreatedAt();
        vo.updatedAt = c.getUpdatedAt();
        return vo;
    }
}
