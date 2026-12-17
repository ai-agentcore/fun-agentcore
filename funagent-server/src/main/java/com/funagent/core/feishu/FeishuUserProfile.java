package com.funagent.core.feishu;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** 飞书 authen/v1/user_info 中解析的用户字段 */
@Getter
@AllArgsConstructor
public class FeishuUserProfile {
    private final String openId;
    private final String unionId;
    private final String email;
    private final String name;
    private final String enName;
    private final String avatarUrl;
}
