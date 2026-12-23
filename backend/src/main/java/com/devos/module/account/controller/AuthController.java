package com.devos.module.account.controller;

import com.devos.common.Result;
import com.devos.module.account.dto.LoginRequest;
import com.devos.module.account.dto.RegisterRequest;
import com.devos.module.account.service.AuthService;
import com.devos.module.account.vo.LoginVO;
import com.devos.module.account.vo.UserProfileVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** API-01 注册账号 */
    @PostMapping("/register")
    public Result<UserProfileVO> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    /** API-02 登录并签发 JWT */
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    /** API-03 退出登录（无状态 JWT，服务端无需清理，前端清除本地凭证） */
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.ok();
    }
}
