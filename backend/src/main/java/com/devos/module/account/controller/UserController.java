package com.devos.module.account.controller;

import com.devos.common.Result;
import com.devos.module.account.dto.ChangePasswordRequest;
import com.devos.module.account.dto.UpdateProfileRequest;
import com.devos.module.account.dto.UpdateSettingRequest;
import com.devos.module.account.service.UserService;
import com.devos.module.account.vo.UserProfileVO;
import com.devos.module.account.vo.UserSettingVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /** API-04 查询当前用户资料 */
    @GetMapping("/profile")
    public Result<UserProfileVO> getProfile() {
        return Result.ok(userService.getProfile());
    }

    /** API-05 修改昵称、简介、头像 */
    @PutMapping("/profile")
    public Result<UserProfileVO> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return Result.ok(userService.updateProfile(request));
    }

    /** API-06 修改密码（校验原密码） */
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(request);
        return Result.ok();
    }

    /** G-09 查询个人偏好设置 */
    @GetMapping("/settings")
    public Result<UserSettingVO> getSettings() {
        return Result.ok(userService.getSettings());
    }

    /** G-09 修改个人偏好设置 */
    @PutMapping("/settings")
    public Result<UserSettingVO> updateSettings(@Valid @RequestBody UpdateSettingRequest request) {
        return Result.ok(userService.updateSettings(request));
    }
}
