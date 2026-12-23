package com.devos.module.account.vo;

import lombok.Data;

@Data
public class LoginVO {

    private String token;
    private long expiresIn;
    private UserProfileVO user;

    public LoginVO(String token, long expiresIn, UserProfileVO user) {
        this.token = token;
        this.expiresIn = expiresIn;
        this.user = user;
    }
}
