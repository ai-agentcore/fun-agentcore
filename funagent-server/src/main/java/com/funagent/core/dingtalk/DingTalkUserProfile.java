package com.funagent.core.dingtalk;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DingTalkUserProfile {

    private String unionId;
    private String openId;
    private String nick;
    private String mobile;
    private String email;
    private String avatarUrl;
}
