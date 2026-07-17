package com.flowora.hr.modules.notification;

import com.flowora.hr.modules.notification.entity.NotificationMessage;
import com.flowora.hr.modules.notification.entity.NotificationSendLog;
import com.flowora.hr.modules.notification.mapper.NotificationMessageMapper;
import com.flowora.hr.modules.notification.mapper.NotificationSendLogMapper;
import com.flowora.hr.modules.notification.service.NotificationRecipientResolver;
import com.flowora.hr.modules.notification.service.impl.NotificationDeliveryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationDeliveryServiceImplTests {
    private final NotificationSendLogMapper logs = mock(NotificationSendLogMapper.class);
    private final NotificationMessageMapper messages = mock(NotificationMessageMapper.class);
    private final NotificationRecipientResolver recipients = mock(NotificationRecipientResolver.class);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<JavaMailSender> mailSenders = mock(ObjectProvider.class);
    private final RedissonClient redisson = mock(RedissonClient.class);
    private final RLock lock = mock(RLock.class);
    private NotificationDeliveryServiceImpl service;

    @BeforeEach
    void setUp() {
        when(redisson.getLock("lock:job:notification-email-retry")).thenReturn(lock);
        service = new NotificationDeliveryServiceImpl(logs, messages, recipients, mailSenders, redisson);
    }

    @Test
    void sendsPendingEmailAndMarksLogAsSent() {
        NotificationSendLog log = pendingLog(1L, 0);
        NotificationMessage message = new NotificationMessage();
        message.setTitle("提醒"); message.setContent("请处理待办");
        JavaMailSender sender = mock(JavaMailSender.class);
        when(lock.tryLock()).thenReturn(true);
        when(logs.selectList(any())).thenReturn(List.of(log));
        when(messages.selectById(1L)).thenReturn(message);
        when(recipients.emailOf(10L)).thenReturn(Optional.of("employee@example.com"));
        when(mailSenders.getIfAvailable()).thenReturn(sender);

        service.retryPendingEmails();

        assertEquals("SENT", log.getSendStatus());
        assertEquals("employee@example.com", log.getTargetAddress());
        verify(sender).send(any(org.springframework.mail.SimpleMailMessage.class));
        verify(logs).updateById(log);
        verify(lock).unlock();
    }

    @Test
    void usesConfiguredFromAddressForOutgoingEmail() {
        NotificationSendLog log = pendingLog(4L, 0);
        NotificationMessage message = new NotificationMessage();
        message.setTitle("提醒"); message.setContent("请处理待办");
        JavaMailSender sender = mock(JavaMailSender.class);
        ReflectionTestUtils.setField(service, "mailFrom", "no-reply@example.test");
        when(lock.tryLock()).thenReturn(true);
        when(logs.selectList(any())).thenReturn(List.of(log));
        when(messages.selectById(4L)).thenReturn(message);
        when(recipients.emailOf(10L)).thenReturn(Optional.of("employee@example.com"));
        when(mailSenders.getIfAvailable()).thenReturn(sender);

        service.retryPendingEmails();

        var mail = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(mail.capture());
        assertEquals("no-reply@example.test", mail.getValue().getFrom());
    }

    @Test
    void skipsEmailWithoutRetryWhenRecipientHasNoAddress() {
        NotificationSendLog log = pendingLog(2L, 2);
        when(lock.tryLock()).thenReturn(true);
        when(logs.selectList(any())).thenReturn(List.of(log));
        when(messages.selectById(2L)).thenReturn(new NotificationMessage());
        when(recipients.emailOf(10L)).thenReturn(Optional.empty());

        service.retryPendingEmails();

        assertEquals("SKIPPED", log.getSendStatus());
        assertEquals(2, log.getRetryCount());
        verifyNoInteractions(mailSenders);
        verify(logs).updateById(log);
    }

    @Test
    void doesNotSendAnEmailForADeletedMessage() {
        NotificationSendLog log = pendingLog(3L, 0);
        NotificationMessage deleted = new NotificationMessage();
        deleted.setIsDeleted(1);
        when(lock.tryLock()).thenReturn(true);
        when(logs.selectList(any())).thenReturn(List.of(log));
        when(messages.selectById(3L)).thenReturn(deleted);

        service.retryPendingEmails();

        assertEquals("DEAD", log.getSendStatus());
        verifyNoInteractions(recipients, mailSenders);
        verify(logs).updateById(log);
    }

    @Test
    void doesNotQueryOrSendWhenAnotherNodeOwnsTheRetryLock() {
        when(lock.tryLock()).thenReturn(false);

        service.retryPendingEmails();

        verifyNoInteractions(logs, messages, recipients, mailSenders);
        verify(lock, never()).unlock();
    }

    private NotificationSendLog pendingLog(Long messageId, int retryCount) {
        NotificationSendLog value = new NotificationSendLog();
        value.setMessageId(messageId); value.setReceiverUserId(10L); value.setChannel("EMAIL"); value.setSendStatus("PENDING");
        value.setRetryCount(retryCount); value.setNextRetryTime(LocalDateTime.now().minusMinutes(1));
        return value;
    }
}
