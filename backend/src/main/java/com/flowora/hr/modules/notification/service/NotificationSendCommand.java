package com.flowora.hr.modules.notification.service;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotEmpty; import java.util.List; import java.util.Map;
public record NotificationSendCommand(@NotBlank String requestId, @NotBlank String templateCode, @NotEmpty List<Long> receiverUserIds, Map<String, String> variables, @NotBlank String businessType, Long businessId, String priority) { }
