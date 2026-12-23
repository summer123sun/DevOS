package com.devos.module.account.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.devos.common.BizException;
import com.devos.common.ErrorCode;
import com.devos.module.account.dto.ChangePasswordRequest;
import com.devos.module.account.dto.UpdateProfileRequest;
import com.devos.module.account.dto.UpdateSettingRequest;
import com.devos.module.account.entity.User;
import com.devos.module.account.entity.UserSetting;
import com.devos.module.account.mapper.UserMapper;
import com.devos.module.account.mapper.UserSettingMapper;
import com.devos.module.account.vo.UserProfileVO;
import com.devos.module.account.vo.UserSettingVO;
import com.devos.security.UserContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * M1 个人资料、密码与偏好设置。所有读写都限定在 UserContext 当前用户。
 */
@Service
public class UserService {

    private static final Set<Integer> ALLOWED_PAGE_SIZES = Set.of(10, 20, 50);

    private final UserMapper userMapper;
    private final UserSettingMapper userSettingMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserMapper userMapper, UserSettingMapper userSettingMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.userSettingMapper = userSettingMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public UserProfileVO getProfile() {
        return UserProfileVO.from(requireCurrentUser());
    }

    @Transactional
    public UserProfileVO updateProfile(UpdateProfileRequest request) {
        Long userId = UserContext.requireUserId();
        String nickname = trimToNull(request.getNickname());
        String bio = trimToNull(request.getBio());
        String avatarUrl = trimToNull(request.getAvatarUrl());
        if (avatarUrl != null && !(avatarUrl.startsWith("http://") || avatarUrl.startsWith("https://"))) {
            throw new BizException(ErrorCode.BAD_REQUEST, "头像地址需以 http:// 或 https:// 开头");
        }
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getNickname, nickname)
                .set(User::getBio, bio)
                .set(User::getAvatarUrl, avatarUrl));
        return UserProfileVO.from(userMapper.selectById(userId));
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = requireCurrentUser();
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "原密码不正确");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "新密码不能与原密码相同");
        }
        User update = new User();
        update.setId(user.getId());
        update.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userMapper.updateById(update);
    }

    public UserSettingVO getSettings() {
        return UserSettingVO.from(getOrCreateSetting(UserContext.requireUserId()));
    }

    @Transactional
    public UserSettingVO updateSettings(UpdateSettingRequest request) {
        Long userId = UserContext.requireUserId();
        if (request.getPageSize() != null && !ALLOWED_PAGE_SIZES.contains(request.getPageSize())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "每页条数仅支持 10、20 或 50");
        }
        UserSetting setting = getOrCreateSetting(userId);
        if (request.getTheme() != null) {
            setting.setTheme(request.getTheme());
        }
        if (request.getEditorMode() != null) {
            setting.setEditorMode(request.getEditorMode());
        }
        if (request.getPageSize() != null) {
            setting.setPageSize(request.getPageSize());
        }
        if (request.getAiEnabled() != null) {
            setting.setAiEnabled(request.getAiEnabled());
        }
        userSettingMapper.updateById(setting);
        return UserSettingVO.from(userSettingMapper.selectById(setting.getId()));
    }

    private User requireCurrentUser() {
        User user = userMapper.selectById(UserContext.requireUserId());
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return user;
    }

    private UserSetting getOrCreateSetting(Long userId) {
        UserSetting setting = userSettingMapper.selectOne(
                Wrappers.<UserSetting>lambdaQuery().eq(UserSetting::getUserId, userId).last("LIMIT 1"));
        if (setting != null) {
            return setting;
        }
        setting = new UserSetting();
        setting.setUserId(userId);
        setting.setTheme("light");
        setting.setEditorMode("split");
        setting.setPageSize(10);
        setting.setAiEnabled(1);
        userSettingMapper.insert(setting);
        return setting;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
