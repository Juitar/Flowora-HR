package com.flowora.hr.modules.salary.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.event.SalaryApprovalCompletedEvent;
import com.flowora.hr.modules.salary.integration.SalaryApprovalCallbackAckGateway;
import com.flowora.hr.modules.salary.service.SalaryApprovalEventConsumer;
import com.flowora.hr.modules.salary.service.SalaryApprovalEventHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
public class SalaryApprovalEventConsumerImpl implements SalaryApprovalEventConsumer {
    private static final String CONSUMER = "flowora-salary";
    private final SalaryApprovalEventHandler handler;
    private final ObjectProvider<SalaryApprovalCallbackAckGateway> ackGatewayProvider;

    public SalaryApprovalEventConsumerImpl(SalaryApprovalEventHandler handler,
                                           ObjectProvider<SalaryApprovalCallbackAckGateway> ackGatewayProvider) {
        this.handler = handler;
        this.ackGatewayProvider = ackGatewayProvider;
    }

    @Override
    public void consume(SalaryApprovalCompletedEvent event) {
        try {
            handler.handle(event);
            ack(event, "CONSUMED", null, null);
        } catch (RuntimeException exception) {
            boolean business = exception instanceof BusinessException;
            ack(event, business ? "FAILED" : "RETRYABLE_FAILED",
                    business ? String.valueOf(((BusinessException) exception).getCode())
                            : exception.getClass().getSimpleName(), sanitize(exception.getMessage()));
            throw exception;
        }
    }

    private void ack(SalaryApprovalCompletedEvent event, String status, String code, String summary) {
        SalaryApprovalCallbackAckGateway gateway = ackGatewayProvider.getIfAvailable();
        if (gateway == null) throw new IllegalStateException("审批中心回调确认契约尚未装配");
        String eventId = event == null ? "INVALID" : event.getEventId();
        gateway.ack(eventId, CONSUMER, status, code, summary,
                UUID.nameUUIDFromBytes((eventId + ':' + status + ':' + CONSUMER)
                        .getBytes(StandardCharsets.UTF_8)).toString());
    }

    private String sanitize(String value) {
        if (value == null || value.isBlank()) return "薪资审批回调消费失败";
        return value.length() > 200 ? value.substring(0, 200) : value;
    }
}
