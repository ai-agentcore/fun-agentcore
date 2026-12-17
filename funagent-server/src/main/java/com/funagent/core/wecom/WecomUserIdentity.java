package com.funagent.core.wecom;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 企业微信用户身份信息（通过 code 换取）。
 */
@Data
@AllArgsConstructor
public class WecomUserIdentity {

    /** 企业成员 UserId（企业内部成员时有值） */
    private String userId;

    /** 非企业成员的 OpenId（外部联系人时有值） */
    private String openId;

    /**
     * 获取有效的用户标识：优先使用 userId，其次使用 openId。
     */
    public String getEffectiveId() {
        return userId != null && !userId.isEmpty() ? userId : openId;
    }
}
