package com.flowora.hr.modules.notification.controller;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.flowora.hr.modules.notification.entity.*;
import java.time.LocalDateTime;

public final class NotificationApiModels {
    private NotificationApiModels() {}
    public record MessageView(@JsonSerialize(using = ToStringSerializer.class) Long id,
                              String businessType,
                              @JsonSerialize(using = ToStringSerializer.class) Long businessId,
                              String templateCode, String title, String content, String linkUrl,
                              String priority, String readStatus, LocalDateTime readTime) {}
    public record TemplateView(Long id, String templateCode, String templateName, String channel, String titleTemplate, String contentTemplate, String variablesSchema, Boolean enabled) {}
    public record TemplateRequest(String templateCode, String templateName, String channel, String titleTemplate, String contentTemplate, String variablesSchema, Boolean enabled) {}
    public record SendLogView(Long id, Long messageId, Long receiverUserId, String channel, String targetAddress, String sendStatus, Integer retryCount, LocalDateTime nextRetryTime, String errorMessage, LocalDateTime sentTime) {}
    public static MessageView message(NotificationMessage v) { return new MessageView(v.getId(),v.getBusinessType(),v.getBusinessId(),v.getTemplateCode(),v.getTitle(),v.getContent(),v.getLinkUrl(),v.getPriority(),v.getReadStatus(),v.getReadTime()); }
    public static TemplateView template(NotificationTemplate v) { return new TemplateView(v.getId(),v.getTemplateCode(),v.getTemplateName(),v.getChannel(),v.getTitleTemplate(),v.getContentTemplate(),v.getVariablesSchema(),v.getEnabled()); }
    public static NotificationTemplate template(TemplateRequest v, Long id) { NotificationTemplate e=new NotificationTemplate(); e.setId(id);e.setTemplateCode(v.templateCode());e.setTemplateName(v.templateName());e.setChannel(v.channel());e.setTitleTemplate(v.titleTemplate());e.setContentTemplate(v.contentTemplate());e.setVariablesSchema(v.variablesSchema());e.setEnabled(v.enabled());return e; }
    public static SendLogView log(NotificationSendLog v) { return new SendLogView(v.getId(),v.getMessageId(),v.getReceiverUserId(),v.getChannel(),v.getTargetAddress(),v.getSendStatus(),v.getRetryCount(),v.getNextRetryTime(),v.getErrorMessage(),v.getSentTime()); }
}
