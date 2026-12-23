package com.devos.module.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("ai_message")
public class AiMessage {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long conversationId;
    private Long userId;
    /** 0 用户提问，1 模型回答 */
    private Integer role;
    private String content;
    /** JSON 数组：[{sourceType,sourceId,title,snippet,route}] */
    private String refJson;
    private Integer tokenUsed;
    private LocalDateTime createdAt;
}
