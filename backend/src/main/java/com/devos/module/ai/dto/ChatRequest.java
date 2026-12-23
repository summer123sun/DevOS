package com.devos.module.ai.dto;

import lombok.Data;

@Data
public class ChatRequest {

    private String question;
    private Long conversationId;
}
