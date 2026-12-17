package com.funagent.core.feishu;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FeishuUserProfileTest {

    @Test
    void holdsParsedFields() {
        FeishuUserProfile p =
                new FeishuUserProfile("ou-1", "on-2", "u@feishu.cn", "张三", "zhang", "https://a/1.png");
        assertThat(p.getOpenId()).isEqualTo("ou-1");
        assertThat(p.getUnionId()).isEqualTo("on-2");
        assertThat(p.getEmail()).isEqualTo("u@feishu.cn");
        assertThat(p.getName()).isEqualTo("张三");
        assertThat(p.getEnName()).isEqualTo("zhang");
        assertThat(p.getAvatarUrl()).isEqualTo("https://a/1.png");
    }
}
