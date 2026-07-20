package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.process.dto.CancelProcessRequest;
import com.flowora.hr.modules.process.dto.StartProcessCommand;
import com.flowora.hr.modules.process.dto.UrgeTaskRequest;
import com.flowora.hr.modules.process.service.ProcessApplicationService;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;
import com.flowora.hr.modules.process.vo.ProcessHistoryVO;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import com.flowora.hr.modules.transfer.vo.ApprovalTimelineItem;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.ArrayList;
import java.util.Set;

/** Adapter from the employee-flow module to the approval module's public service. */
@Component
@Slf4j
public class ProcessTransferApprovalGateway implements ApprovalGateway {
    private final ProcessApplicationService processes;
    private final UserIdentityQueryService identities;
    private final TransferActorProvider actor;

    public ProcessTransferApprovalGateway(ProcessApplicationService processes,
                                          UserIdentityQueryService identities,
                                          TransferActorProvider actor) {
        this.processes = processes;
        this.identities = identities;
        this.actor = actor;
    }

    @Override
    public ApprovalStartResult start(ApprovalStartCommand request) {
        try {
            ProcessDetailVO detail = processes.start(new StartProcessCommand(
                    request.processType(), request.businessModule(), request.businessId(), request.businessCode(),
                    request.title(), request.callbackKey(), request.variables(), request.requestId(),
                    request.submitRound(), null), principal(request.applicantId()));
            if (detail == null || detail.instanceId() == null || detail.instanceId().isBlank()
                    || detail.status() == null || detail.status().isBlank()) {
                throw unavailable("审批中心未返回有效的流程实例");
            }
            return new ApprovalStartResult(Long.valueOf(detail.instanceId()), detail.status(),
                    detail.currentTask() == null ? null : detail.currentTask().nodeName(), detail.version());
        } catch (NumberFormatException ex) {
            log.error("审批中心返回非法实例编号，processType={}, businessId={}, applicantId={}, instanceId={}",
                    request.processType(), request.businessId(), request.applicantId(),
                    ex.getMessage());
            throw unavailable("审批中心返回的流程实例编号无效");
        } catch (BusinessException ex) {
            log.warn("入转调离审批启动被拒绝，processType={}, businessId={}, applicantId={}, code={}, message={}",
                    request.processType(), request.businessId(), request.applicantId(), ex.getCode(), ex.getMessage());
            throw ex;
        } catch (RuntimeException ex) {
            log.error("入转调离审批启动发生未预期异常，processType={}, businessId={}, applicantId={}",
                    request.processType(), request.businessId(), request.applicantId(), ex);
            throw unavailable("审批启动失败，请检查审批申请人、流程路由和审批人配置");
        }
    }

    @Override
    public void cancel(Long processInstanceId, String requestId) {
        ProcessDetailVO detail = detail(processInstanceId);
        processes.cancel(processInstanceId, new CancelProcessRequest(detail.version(), requestId, null), currentPrincipal());
    }

    @Override
    public void urge(Long processInstanceId, String requestId) {
        ProcessDetailVO detail = detail(processInstanceId);
        if (detail.currentTask() != null) {
            processes.urge(Long.valueOf(detail.currentTask().taskId()), new UrgeTaskRequest(requestId, null), currentPrincipal());
        }
    }

    @Override
    public List<ApprovalTimelineItem> timeline(Long processInstanceId) {
        return timeline(detail(processInstanceId));
    }

    @Override
    public List<ApprovalTimelineItem> timeline(Long processInstanceId, Long applicantId) {
        return timeline(detail(processInstanceId, principal(applicantId)));
    }

    @Override
    public ApprovalRuntime runtime(Long processInstanceId) {
        return runtime(detail(processInstanceId));
    }

    @Override
    public ApprovalRuntime runtime(Long processInstanceId, Long applicantId) {
        return runtime(detail(processInstanceId, principal(applicantId)));
    }

    @Override
    public String status(Long processInstanceId, Long applicantId) {
        return detail(processInstanceId, principal(applicantId)).status();
    }

    private List<ApprovalTimelineItem> timeline(ProcessDetailVO detail) {
        List<ApprovalTimelineItem> items = new ArrayList<>(detail.history().stream()
                .map(item -> new ApprovalTimelineItem(actionLabel(item.action()), item.operatorName(),
                        item.toStatus(), item.comment(), item.operatedAt()))
                .toList());
        String terminal = terminalLabel(detail.status());
        if (terminal != null) {
            items.add(new ApprovalTimelineItem(terminal, null, detail.status(), null, detail.completedAt()));
        }
        return List.copyOf(items);
    }

    private ApprovalRuntime runtime(ProcessDetailVO detail) {
        boolean firstTaskProcessed = detail.history().stream().map(ProcessHistoryVO::action)
                .anyMatch(action -> "APPROVE".equals(action) || "REJECT".equals(action));
        String currentNodeName = detail.currentTask() == null ? terminalLabel(detail.status()) : detail.currentTask().nodeName();
        return new ApprovalRuntime(currentNodeName, null,
                firstTaskProcessed);
    }

    private String actionLabel(String action) {
        return switch (action) {
            case "SUBMIT" -> "发起申请";
            case "APPROVE" -> "审批通过";
            case "REJECT" -> "审批驳回";
            case "CANCEL" -> "撤回申请";
            case "URGE" -> "催办提醒";
            case "ESCALATE" -> "超时升级";
            default -> action;
        };
    }

    private String terminalLabel(String status) {
        if (status == null) return null;
        return switch (status) {
            case "APPROVED" -> "完成";
            case "REJECTED" -> "已驳回";
            case "CANCELLED" -> "已撤回";
            case "TERMINATED" -> "已终止";
            default -> null;
        };
    }

    private ProcessDetailVO detail(Long processInstanceId) {
        return detail(processInstanceId, currentPrincipal());
    }

    private ProcessDetailVO detail(Long processInstanceId, AuthPrincipal principal) {
        return processes.detail(processInstanceId, principal);
    }

    private AuthPrincipal currentPrincipal() {
        return principal(actor.userId());
    }

    private AuthPrincipal principal(Long userId) {
        UserIdentityQueryService.UserIdentity identity = identities.findActiveByUserId(userId)
                .orElseThrow(() -> unavailable("审批申请人账户不可用"));
        return new AuthPrincipal(identity.userId(), identity.employeeId(), null, identity.displayName(), 0,
                List.of(), Set.of("process:task:urge"));
    }

    private BusinessException unavailable(String message) {
        return new BusinessException(TransferErrorCode.INTEGRATION_UNAVAILABLE, message);
    }
}
