package com.devos.module.account.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.module.account.dto.LoginRequest;
import com.devos.module.account.dto.RegisterRequest;
import com.devos.module.account.entity.User;
import com.devos.module.account.entity.UserSetting;
import com.devos.module.account.mapper.UserMapper;
import com.devos.module.account.mapper.UserSettingMapper;
import com.devos.module.account.vo.LoginVO;
import com.devos.module.account.vo.UserProfileVO;
import com.devos.security.JwtUtil;
import com.devos.security.LoginUser;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * M1 注册 / 登录。归属与凭据规则集中在服务层。
 */
@Service
public class AuthService {

    private final UserMapper userMapper;
    private final UserSettingMapper userSettingMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final LoginAttemptService loginAttemptService;

    public AuthService(UserMapper userMapper, UserSettingMapper userSettingMapper,
                       PasswordEncoder passwordEncoder, JwtUtil jwtUtil,
                       LoginAttemptService loginAttemptService) {
        this.userMapper = userMapper;
        this.userSettingMapper = userSettingMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.loginAttemptService = loginAttemptService;
    }

    @Transactional
    public UserProfileVO register(RegisterRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userMapper.selectCount(Wrappers.<User>lambdaQuery().eq(User::getUsername, username)) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "用户名已存在");
        }
        if (userMapper.selectCount(Wrappers.<User>lambdaQuery().eq(User::getEmail, email)) > 0) {
            throw new BizException(ErrorCode.CONFLICT, "邮箱已被注册");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setNickname(username);
        user.setRole(0);
        user.setStatus(0);
        userMapper.insert(user);

        UserSetting setting = new UserSetting();
        setting.setUserId(user.getId());
        setting.setTheme("light");
        setting.setEditorMode("split");
        setting.setPageSize(10);
        setting.setAiEnabled(1);
        userSettingMapper.insert(setting);

        return UserProfileVO.from(userMapper.selectById(user.getId()));
    }

    public LoginVO login(LoginRequest request) {
        String account = request.getAccount().trim();
        loginAttemptService.checkLocked(account);

        User user = userMapper.selectOne(Wrappers.<User>lambdaQuery()
                .eq(User::getUsername, account)
                .or()
                .eq(User::getEmail, account.toLowerCase(Locale.ROOT))
                .last("LIMIT 1"));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            loginAttemptService.recordFailure(account);
            throw new BizException(ErrorCode.UNAUTHORIZED, "账号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 1) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号已被禁用，请联系管理员");
        }

        loginAttemptService.reset(account);

        User update = new User();
        update.setId(user.getId());
        update.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(update);

        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getRole());
        String token = jwtUtil.generate(loginUser);
        return new LoginVO(token, jwtUtil.getExpireSeconds(), UserProfileVO.from(user));
    }
}
