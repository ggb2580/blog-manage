package com.blog.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/** 可选邮件通知：未开启或 SMTP 未配置时静默跳过，不影响主流程 */
@Slf4j
@Service
public class MailService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean enabled;
    private final String from;
    private final String adminTo;

    public MailService(ObjectProvider<JavaMailSender> mailSenderProvider,
                       @Value("${app.mail.enabled:false}") boolean enabled,
                       @Value("${spring.mail.username:}") String from,
                       @Value("${app.mail.admin-to:}") String adminTo) {
        this.mailSenderProvider = mailSenderProvider;
        this.enabled = enabled;
        this.from = from;
        this.adminTo = adminTo;
    }

    public void send(String to, String subject, String text) {
        if (!enabled || to == null || to.isBlank() || from == null || from.isBlank()) return;
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) return;
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(text);
            sender.send(message);
        } catch (Exception e) {
            log.warn("发送通知邮件失败 to={}: {}", to, e.getMessage());
        }
    }

    public void notifyAdmin(String subject, String text) {
        send(adminTo, subject, text);
    }
}
