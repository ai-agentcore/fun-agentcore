package com.funagent.service;

import com.funagent.entity.EmailConfig;

/**
 * 通用邮件发送：根据给定配置发送邮件。
 */
public interface MailSendService {

    /**
     * 使用指定配置发送邮件。
     *
     * @param to      收件人邮箱
     * @param subject 主题
     * @param textBody 正文（纯文本）
     * @param config  邮件服务配置（含 SMTP、账号、密码等）
     */
    void sendMail(String to, String subject, String textBody, EmailConfig config);
}
