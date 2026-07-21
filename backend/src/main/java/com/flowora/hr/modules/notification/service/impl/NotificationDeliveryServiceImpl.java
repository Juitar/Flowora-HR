package com.flowora.hr.modules.notification.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.notification.entity.NotificationMessage;
import com.flowora.hr.modules.notification.entity.NotificationSendLog;
import com.flowora.hr.modules.notification.mapper.NotificationMessageMapper;
import com.flowora.hr.modules.notification.mapper.NotificationSendLogMapper;
import com.flowora.hr.modules.notification.service.NotificationDeliveryService;
import com.flowora.hr.modules.notification.service.NotificationRecipientResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationDeliveryServiceImpl implements NotificationDeliveryService {
    private static final int MAX_RETRY = 3;
    private final NotificationSendLogMapper logs;
    private final NotificationMessageMapper messages;
    private final NotificationRecipientResolver recipients;
    private final ObjectProvider<JavaMailSender> mailSenders;
    private final RedissonClient redisson;

    @Value("${notification.mail.from:}")
    private String mailFrom;

    @Override
    @Scheduled(fixedDelayString = "${notification.retry-interval-ms:60000}")
    public void retryPendingEmails() {
        RLock lock = redisson.getLock("lock:job:notification-email-retry");
        if (!lock.tryLock()) return;
        try {
            List<NotificationSendLog> pending = logs.selectList(new LambdaQueryWrapper<NotificationSendLog>()
                    .eq(NotificationSendLog::getChannel, "EMAIL")
                    .in(NotificationSendLog::getSendStatus, List.of("PENDING", "FAILED"))
                    .eq(NotificationSendLog::getIsDeleted, 0)
                    .le(NotificationSendLog::getNextRetryTime, LocalDateTime.now())
                    .last("LIMIT 100"));
            pending.forEach(this::deliver);
        } finally {
            lock.unlock();
        }
    }

    private void deliver(NotificationSendLog log) {
        try {
            NotificationMessage message = messages.selectById(log.getMessageId());
            if (message == null || Integer.valueOf(1).equals(message.getIsDeleted())) {
                log.setSendStatus("DEAD");
                log.setErrorMessage("关联站内信已删除或不存在");
                logs.updateById(log);
                return;
            }
            String address = recipients.emailOf(log.getReceiverUserId()).orElse(null);
            if (address == null) {
                log.setSendStatus("SKIPPED");
                log.setErrorMessage("接收人没有可用邮箱，已保留站内信");
                log.setNextRetryTime(null);
                logs.updateById(log);
                return;
            }
            SimpleMailMessage mail = new SimpleMailMessage();
            if (StringUtils.hasText(mailFrom)) mail.setFrom(mailFrom);
            mail.setTo(address); mail.setSubject(message.getTitle()); mail.setText(message.getContent());
            JavaMailSender mailSender = mailSenders.getIfAvailable();
            if (mailSender == null) throw new IllegalStateException("邮件通道未配置");
            mailSender.send(mail);
            log.setTargetAddress(address); log.setSendStatus("SENT"); log.setSentTime(LocalDateTime.now()); log.setErrorMessage(null);
        } catch (Exception exception) {
            int attempts = log.getRetryCount() + 1;
            log.setRetryCount(attempts); log.setErrorMessage(truncate(exception.getMessage()));
            if (attempts >= MAX_RETRY) log.setSendStatus("DEAD");
            else { log.setSendStatus("FAILED"); log.setNextRetryTime(LocalDateTime.now().plusMinutes(attempts == 1 ? 1 : attempts == 2 ? 5 : 30)); }
        }
        logs.updateById(log);
    }

    private String truncate(String message) { return message == null ? "邮件发送失败" : message.substring(0, Math.min(message.length(), 500)); }
}
