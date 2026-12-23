package com.devos.module.account.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateProfileRequest {

    @Size(max = 50, message = "昵称不能超过 50 个字符")
    private String nickname;

    @Size(max = 255, message = "个人简介不能超过 255 个字符")
    private String bio;

    @Size(max = 255, message = "头像地址不能超过 255 个字符")
    private String avatarUrl;
}
