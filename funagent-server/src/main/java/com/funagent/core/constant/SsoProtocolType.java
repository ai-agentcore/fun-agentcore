package com.funagent.core.constant;

/** Values stored in {@code auth_config.sso_protocol_type}. */
public final class SsoProtocolType {

    public static final String WECOM_SSO = "WECOM_SSO";

    /** 飞书网页应用 SSO（OAuth + QR SDK），独立 auth_config 行 */
    public static final String FEISHU_SSO = "FEISHU_SSO";

    /** 钉钉网页扫码 SSO（OAuth + ddlogin.js），独立 auth_config 行 */
    public static final String DINGTALK_SSO = "DINGTALK_SSO";

    private SsoProtocolType() {}
}
