package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import com.flowora.hr.modules.transfer.vo.ApprovalTimelineItem;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/** Fails closed until the owning module supplies a concrete adapter. */
@Configuration
public class TransferIntegrationFallbackConfig {
    @Bean @ConditionalOnMissingBean
    TransferActorProvider unavailableTransferActorProvider() {
        return new TransferActorProvider() {
            public Long userId() { throw unavailable("认证上下文尚未接入"); }
            public Long employeeId() { throw unavailable("认证上下文尚未接入"); }
        };
    }

    @Bean @ConditionalOnMissingBean
    ApprovalGateway unavailableApprovalGateway() {
        return new ApprovalGateway() {
            public ApprovalStartResult start(ApprovalStartCommand command) { throw unavailable("审批中心尚未接入"); }
            public void cancel(Long id, String requestId) { throw unavailable("审批中心尚未接入"); }
            public void urge(Long id, String requestId) { throw unavailable("审批中心尚未接入"); }
            public List<ApprovalTimelineItem> timeline(Long id) { throw unavailable("审批中心尚未接入"); }
            public ApprovalRuntime runtime(Long id) { throw unavailable("审批中心尚未接入"); }
        };
    }

    @Bean @ConditionalOnMissingBean
    AccountLifecycleGateway unavailableAccountLifecycleGateway() {
        return new AccountLifecycleGateway() {
            public AccountResult create(AccountCreateCommand command) { throw unavailable("认证账号服务尚未接入"); }
            public AccountResult disable(AccountDisableCommand command) { throw unavailable("认证账号服务尚未接入"); }
        };
    }

    @Bean @ConditionalOnMissingBean
    TransferDataScopeGateway unavailableTransferDataScopeGateway() {
        return (permission, employeeId, departmentIds) -> { throw unavailable("权限中心尚未接入"); };
    }

    @Bean @ConditionalOnMissingBean
    TransferAttachmentGateway unavailableTransferAttachmentGateway() {
        return new TransferAttachmentGateway() {
            public void bind(java.util.Collection<Long> ids, String type, Long id, String requestId) { throw unavailable("文件附件服务尚未接入"); }
            public Long storeExport(String name, byte[] content, Long taskId, Long operatorId, String requestId) { throw unavailable("文件附件服务尚未接入"); }
        };
    }

    @Bean @ConditionalOnMissingBean
    TransferAuditGateway unavailableTransferAuditGateway() {
        return (operation, processId, employeeId, operatorId, summary) -> { throw unavailable("审计服务尚未接入"); };
    }

    @Bean @ConditionalOnMissingBean
    TransferNotificationGateway unavailableTransferNotificationGateway() {
        return (template, users, processId, variables, requestId) -> { throw unavailable("通知服务尚未接入"); };
    }

    @Bean @ConditionalOnMissingBean
    AttendanceLifecycleGateway unavailableAttendanceLifecycleGateway() {
        return (employeeId, date, requestId) -> { throw unavailable("考勤服务尚未接入"); };
    }

    @Bean @ConditionalOnMissingBean
    TransferEventPublisher unavailableTransferEventPublisher() {
        return (eventType, payload) -> { throw unavailable("事件发布服务尚未接入"); };
    }

    private static BusinessException unavailable(String message) {
        return new BusinessException(TransferErrorCode.INTEGRATION_UNAVAILABLE, message);
    }
}
