package com.funagent.service.impl;

import com.funagent.entity.EmailConfig;
import com.funagent.service.MailSendService;
import java.util.Properties;
import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class MailSendServiceImpl implements MailSendService {

    @Override
    public void sendMail(String to, String subject, String textBody, EmailConfig config) {
        if (config == null || !StringUtils.hasText(config.getSmtpHost()) || !StringUtils.hasText(to)) {
            throw new IllegalArgumentException("邮件配置或收件人不能为空");
        }
        String enc = config.getEncryption() != null ? config.getEncryption().toUpperCase() : "NONE";
        Properties props = new Properties();
        props.put("mail.smtp.host", config.getSmtpHost());
        props.put("mail.smtp.port", String.valueOf(config.getSmtpPort() != null ? config.getSmtpPort() : 25));
        props.put("mail.smtp.auth", "true");
        if ("SSL".equals(enc)) {
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.socketFactory.port", String.valueOf(config.getSmtpPort() != null ? config.getSmtpPort() : 465));
            props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
        } else if ("TLS".equals(enc)) {
            props.put("mail.smtp.starttls.enable", "true");
        }

        Authenticator authenticator = null;
        if (StringUtils.hasText(config.getEmailAccount()) && StringUtils.hasText(config.getAuthPassword())) {
            final String user = config.getEmailAccount();
            final String pass = config.getAuthPassword();
            authenticator = new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(user, pass);
                }
            };
        }
        Session session = Session.getInstance(props, authenticator);
        try {
            MimeMessage message = new MimeMessage(session);
            String from = StringUtils.hasText(config.getSenderEmail()) ? config.getSenderEmail() : config.getEmailAccount();
            String fromName = config.getSenderName() != null ? config.getSenderName() : "";
            message.setFrom(new InternetAddress(from, fromName, "UTF-8"));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(to));
            message.setSubject(subject, "UTF-8");
            message.setText(textBody, "UTF-8");
            message.saveChanges();
            Transport.send(message);
        } catch (Exception e) {
            throw new RuntimeException("发送邮件失败: " + e.getMessage(), e);
        }
    }
}
