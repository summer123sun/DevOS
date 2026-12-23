package com.devos.module.account.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_setting")
public class UserSetting {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private String theme;
    private String editorMode;
    private Integer pageSize;
    private Integer aiEnabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
