package com.devos.module.account.vo;

import com.devos.module.account.entity.User;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户资料视图：永不包含 password_hash。ID 以字符串输出，避免前端精度丢失。
 */
@Data
public class UserProfileVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;
    private String username;
    private String email;
    private String nickname;
    private String avatarUrl;
    private String bio;
    private Integer role;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static UserProfileVO from(User user) {
        UserProfileVO vo = new UserProfileVO();
        vo.id = user.getId();
        vo.username = user.getUsername();
        vo.email = user.getEmail();
        vo.nickname = user.getNickname();
        vo.avatarUrl = user.getAvatarUrl();
        vo.bio = user.getBio();
        vo.role = user.getRole();
        vo.status = user.getStatus();
        vo.createdAt = user.getCreatedAt();
        vo.updatedAt = user.getUpdatedAt();
        return vo;
    }
}
