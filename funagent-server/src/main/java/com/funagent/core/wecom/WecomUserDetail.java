package com.funagent.core.wecom;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 企业微信用户详细信息。
 */
@Data
@AllArgsConstructor
public class WecomUserDetail {

    /** 企业微信 UserId */
    private String userId;

    /** 用户姓名 */
    private String name;

    /** 用户邮箱（email 或 biz_mail） */
    private String email;

    /** 用户头像 URL */
    private String avatarUrl;
}
