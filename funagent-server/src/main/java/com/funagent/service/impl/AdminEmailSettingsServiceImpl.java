package com.funagent.service.impl;

import com.funagent.core.exception.BusinessException;
import com.funagent.core.exception.ErrorCode;
import com.funagent.dto.params.adminsettings.UpdateEmailConfigParam;
import com.funagent.dto.result.adminsettings.EmailConfigResult;
import com.funagent.entity.EmailConfig;
import com.funagent.repository.EmailConfigRepository;
import com.funagent.service.AdminEmailSettingsService;
import com.funagent.service.MailSendService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AdminEmailSettingsServiceImpl implements AdminEmailSettingsService {

    private final EmailConfigRepository emailConfigRepository;
    private final MailSendService mailSendService;

    public AdminEmailSettingsServiceImpl(EmailConfigRepository emailConfigRepository, MailSendService mailSendService) {
        this.emailConfigRepository = emailConfigRepository;
        this.mailSendService = mailSendService;
    }

    @Override
    public EmailConfigResult getEmailConfig() {
        return emailConfigRepository.findFirstByOrderByIdAsc()
                .map(this::toResult)
                .orElseGet(() -> EmailConfigResult.builder().passwordConfigured(false).build());
    }

    @Override
    public EmailConfigResult updateEmailConfig(UpdateEmailConfigParam param) {
        EmailConfig config = emailConfigRepository.findFirstByOrderByIdAsc()
                .orElse(EmailConfig.builder().build());
        config.setSmtpHost(param.getSmtpHost());
        config.setSmtpPort(param.getSmtpPort());
        config.setSenderEmail(param.getFromEmail());
        config.setSenderName(param.getFromName());
        config.setEmailAccount(param.getUsername());
        config.setEncryption(param.getEncryption());
        if (param.getPassword() != null && !param.getPassword().trim().isEmpty()) {
            config.setAuthPassword(param.getPassword().trim());
        }
        config = emailConfigRepository.save(config);
        return toResult(config);
    }

    @Override
    public void sendTestEmail(String toEmail) {
        if (!StringUtils.hasText(toEmail)) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "收件人邮箱不能为空");
        }
        EmailConfig config = emailConfigRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_PARAMETER, "请先保存邮件配置"));
        if (!StringUtils.hasText(config.getSmtpHost())) {
            throw new BusinessException(ErrorCode.INVALID_PARAMETER, "请先保存邮件配置（SMTP 服务器等）");
        }
        mailSendService.sendMail(toEmail, "测试邮件", "这是一封测试邮件，表示当前邮件配置可用。", config);
    }

    private EmailConfigResult toResult(EmailConfig c) {
        return EmailConfigResult.builder()
                .smtpHost(c.getSmtpHost())
                .smtpPort(c.getSmtpPort())
                .fromEmail(c.getSenderEmail())
                .fromName(c.getSenderName())
                .username(c.getEmailAccount())
                .passwordConfigured(StringUtils.hasText(c.getAuthPassword()))
                .encryption(c.getEncryption())
                .build();
    }
}
