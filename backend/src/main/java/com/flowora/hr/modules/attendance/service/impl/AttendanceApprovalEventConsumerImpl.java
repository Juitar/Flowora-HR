package com.flowora.hr.modules.attendance.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.event.AttendanceApprovalCompletedEvent;
import com.flowora.hr.modules.attendance.integration.AttendanceApprovalCallbackAckGateway;
import com.flowora.hr.modules.attendance.service.AttendanceApprovalEventConsumer;
import com.flowora.hr.modules.attendance.service.AttendanceLeaveOvertimeApprovalEventHandler;
import com.flowora.hr.modules.attendance.service.AttendanceRepairApprovalEventHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
public class AttendanceApprovalEventConsumerImpl implements AttendanceApprovalEventConsumer {
    private static final String CONSUMER = "flowora-attendance";
    private final AttendanceLeaveOvertimeApprovalEventHandler leaveOvertimeHandler;
    private final AttendanceRepairApprovalEventHandler repairHandler;
    private final ObjectProvider<AttendanceApprovalCallbackAckGateway> ackGatewayProvider;

    public AttendanceApprovalEventConsumerImpl(AttendanceLeaveOvertimeApprovalEventHandler leaveOvertimeHandler,
                                                AttendanceRepairApprovalEventHandler repairHandler,
                                                ObjectProvider<AttendanceApprovalCallbackAckGateway> ackGatewayProvider) {
        this.leaveOvertimeHandler = leaveOvertimeHandler;
        this.repairHandler = repairHandler;
        this.ackGatewayProvider = ackGatewayProvider;
    }

    @Override
    public void consume(AttendanceApprovalCompletedEvent event) {
        try {
            if (event != null && "CHECKIN_FIX_APPROVAL".equals(event.processType())) repairHandler.handle(event);
            else leaveOvertimeHandler.handle(event);
            ack(event, "CONSUMED", null, null);
        } catch (RuntimeException exception) {
            boolean business = exception instanceof BusinessException;
            ack(event, business ? "FAILED" : "RETRYABLE_FAILED",
                    business ? String.valueOf(((BusinessException) exception).getCode())
                            : exception.getClass().getSimpleName(), sanitize(exception.getMessage()));
            throw exception;
        }
    }

    private void ack(AttendanceApprovalCompletedEvent event, String status, String code, String summary) {
        AttendanceApprovalCallbackAckGateway gateway = ackGatewayProvider.getIfAvailable();
        if (gateway == null) throw new IllegalStateException("审批中心回调确认契约尚未装配");
        String eventId = event == null ? "INVALID" : event.eventId();
        gateway.ack(eventId, CONSUMER, status, code, summary,
                UUID.nameUUIDFromBytes((eventId + ':' + status + ':' + CONSUMER)
                        .getBytes(StandardCharsets.UTF_8)).toString());
    }

    private String sanitize(String value) {
        if (value == null || value.isBlank()) return "考勤审批回调消费失败";
        return value.length() > 200 ? value.substring(0, 200) : value;
    }
}
