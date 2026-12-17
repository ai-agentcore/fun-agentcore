package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.funagent.core.exception.BusinessException;
import com.funagent.dto.params.adminsettings.UpdateEmailConfigParam;
import com.funagent.dto.result.adminsettings.EmailConfigResult;
import com.funagent.entity.EmailConfig;
import com.funagent.repository.EmailConfigRepository;
import com.funagent.service.MailSendService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminEmailSettingsServiceImplTest {

    @Mock
    private EmailConfigRepository emailConfigRepository;

    @Mock
    private MailSendService mailSendService;

    private AdminEmailSettingsServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdminEmailSettingsServiceImpl(emailConfigRepository, mailSendService);
    }

    @Nested
    @DisplayName("getEmailConfig")
    class GetEmailConfig {

        @Test
        void whenNoConfig_returnsResultWithPasswordNotConfigured() {
            when(emailConfigRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());

            EmailConfigResult result = service.getEmailConfig();

            assertThat(result).isNotNull();
            assertThat(result.getPasswordConfigured()).isFalse();
        }

        @Test
        void whenConfigExists_returnsMappedResult() {
            EmailConfig config = EmailConfig.builder()
                    .smtpHost("smtp.example.com")
                    .smtpPort(587)
                    .senderEmail("noreply@example.com")
                    .senderName("Test")
                    .emailAccount("user@example.com")
                    .authPassword("secret")
                    .encryption("TLS")
                    .build();
            when(emailConfigRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(config));

            EmailConfigResult result = service.getEmailConfig();

            assertThat(result).isNotNull();
            assertThat(result.getSmtpHost()).isEqualTo("smtp.example.com");
            assertThat(result.getSmtpPort()).isEqualTo(587);
            assertThat(result.getFromEmail()).isEqualTo("noreply@example.com");
            assertThat(result.getFromName()).isEqualTo("Test");
            assertThat(result.getUsername()).isEqualTo("user@example.com");
            assertThat(result.getPasswordConfigured()).isTrue();
            assertThat(result.getEncryption()).isEqualTo("TLS");
        }
    }

    @Nested
    @DisplayName("updateEmailConfig")
    class UpdateEmailConfig {

        @Test
        void whenNoExistingConfig_createsNewAndSaves() {
            when(emailConfigRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());
            EmailConfig saved = EmailConfig.builder()
                    .smtpHost("smtp.new.com")
                    .smtpPort(465)
                    .build();
            when(emailConfigRepository.save(any(EmailConfig.class))).thenReturn(saved);

            UpdateEmailConfigParam param = new UpdateEmailConfigParam();
            param.setSmtpHost("smtp.new.com");
            param.setSmtpPort(465);
            param.setFromEmail("a@b.com");
            param.setFromName("Sender");
            param.setUsername("user");
            param.setEncryption("SSL");
            param.setPassword("newpass");

            EmailConfigResult result = service.updateEmailConfig(param);

            ArgumentCaptor<EmailConfig> captor = ArgumentCaptor.forClass(EmailConfig.class);
            verify(emailConfigRepository).save(captor.capture());
            EmailConfig captured = captor.getValue();
            assertThat(captured.getSmtpHost()).isEqualTo("smtp.new.com");
            assertThat(captured.getSmtpPort()).isEqualTo(465);
            assertThat(captured.getSenderEmail()).isEqualTo("a@b.com");
            assertThat(captured.getSenderName()).isEqualTo("Sender");
            assertThat(captured.getEmailAccount()).isEqualTo("user");
            assertThat(captured.getAuthPassword()).isEqualTo("newpass");
            assertThat(captured.getEncryption()).isEqualTo("SSL");
            assertThat(result).isNotNull();
        }

        @Test
        void whenPasswordBlank_doesNotUpdatePassword() {
            EmailConfig existing = EmailConfig.builder()
                    .smtpHost("old")
                    .authPassword("oldpass")
                    .build();
            when(emailConfigRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(existing));
            when(emailConfigRepository.save(any(EmailConfig.class))).thenAnswer(i -> i.getArgument(0));

            UpdateEmailConfigParam param = new UpdateEmailConfigParam();
            param.setSmtpHost("new");
            param.setSmtpPort(587);
            param.setFromEmail("x@y.com");
            param.setFromName("");
            param.setUsername("");
            param.setPassword("");
            param.setEncryption("NONE");

            service.updateEmailConfig(param);

            ArgumentCaptor<EmailConfig> captor = ArgumentCaptor.forClass(EmailConfig.class);
            verify(emailConfigRepository).save(captor.capture());
            assertThat(captor.getValue().getAuthPassword()).isEqualTo("oldpass");
        }
    }

    @Nested
    @DisplayName("sendTestEmail")
    class SendTestEmail {

        @Test
        void whenToEmailBlank_throwsBusinessException() {
            assertThatThrownBy(() -> service.sendTestEmail(null))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("收件人邮箱不能为空");
            assertThatThrownBy(() -> service.sendTestEmail(""))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("收件人邮箱不能为空");
            assertThatThrownBy(() -> service.sendTestEmail("   "))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("收件人邮箱不能为空");

            verify(mailSendService, never()).sendMail(any(), any(), any(), any());
        }

        @Test
        void whenNoConfig_throwsBusinessException() {
            when(emailConfigRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.sendTestEmail("test@example.com"))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("请先保存邮件配置");

            verify(mailSendService, never()).sendMail(any(), any(), any(), any());
        }

        @Test
        void whenConfigHasNoSmtpHost_throwsBusinessException() {
            EmailConfig config = EmailConfig.builder().smtpHost(null).build();
            when(emailConfigRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(config));

            assertThatThrownBy(() -> service.sendTestEmail("test@example.com"))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("请先保存邮件配置（SMTP 服务器等）");

            verify(mailSendService, never()).sendMail(any(), any(), any(), any());
        }

        @Test
        void whenConfigValid_callsMailSendService() {
            EmailConfig config = EmailConfig.builder()
                    .smtpHost("smtp.example.com")
                    .smtpPort(587)
                    .build();
            when(emailConfigRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(config));

            service.sendTestEmail("recipient@example.com");

            verify(mailSendService).sendMail(
                    eq("recipient@example.com"),
                    eq("测试邮件"),
                    eq("这是一封测试邮件，表示当前邮件配置可用。"),
                    eq(config));
        }
    }
}
