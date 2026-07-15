package com.flowora.hr.modules.notification.service;
import java.util.List; public record NotificationSendReceipt(String requestId, List<Long> messageIds, String status) { }
