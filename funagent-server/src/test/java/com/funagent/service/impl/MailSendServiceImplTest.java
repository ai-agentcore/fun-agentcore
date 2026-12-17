package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.funagent.entity.EmailConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MailSendServiceImplTest {

    private MailSendServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MailSendServiceImpl();
    }

    @Test
    void sendMail_whenConfigNull_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> service.sendMail("to@example.com", "sub", "body", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("邮件配置或收件人不能为空");
    }

    @Test
    void sendMail_whenSmtpHostBlank_throwsIllegalArgumentException() {
        EmailConfig config = EmailConfig.builder().smtpHost("").smtpPort(587).build();
        assertThatThrownBy(() -> service.sendMail("to@example.com", "sub", "body", config))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("邮件配置或收件人不能为空");
    }

    @Test
    void sendMail_whenToBlank_throwsIllegalArgumentException() {
        EmailConfig config = EmailConfig.builder().smtpHost("smtp.example.com").smtpPort(587).build();
        assertThatThrownBy(() -> service.sendMail(null, "sub", "body", config))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("邮件配置或收件人不能为空");
        assertThatThrownBy(() -> service.sendMail("", "sub", "body", config))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("邮件配置或收件人不能为空");
    }
}
