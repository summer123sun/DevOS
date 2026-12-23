package com.devos.module.account.vo;

import com.devos.module.account.entity.UserSetting;
import lombok.Data;

@Data
public class UserSettingVO {

    private String theme;
    private String editorMode;
    private Integer pageSize;
    private Integer aiEnabled;

    public static UserSettingVO from(UserSetting setting) {
        UserSettingVO vo = new UserSettingVO();
        vo.theme = setting.getTheme();
        vo.editorMode = setting.getEditorMode();
        vo.pageSize = setting.getPageSize();
        vo.aiEnabled = setting.getAiEnabled();
        return vo;
    }
}
