package com.flowora.hr.modules.transfer.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.crypto.EmployeeCryptoService;
import com.flowora.hr.modules.employee.dto.CreateEmployeeCommand;
import com.flowora.hr.modules.employee.dto.EmployeeAccountSyncCommand;
import com.flowora.hr.modules.employee.dto.EmployeeLifecycleChangeCommand;
import com.flowora.hr.modules.employee.enums.LifecycleChangeType;
import com.flowora.hr.modules.employee.service.EmployeeApplicationService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import com.flowora.hr.modules.transfer.entity.*;
import com.flowora.hr.modules.transfer.enums.*;
import com.flowora.hr.modules.transfer.integration.*;
import com.flowora.hr.modules.transfer.mapper.*;
import com.flowora.hr.modules.transfer.service.TransferEffectService;
import com.flowora.hr.modules.transfer.service.TransferApplicationService;
import com.flowora.hr.modules.transfer.vo.ConfirmOnboardResult;
import com.flowora.hr.modules.transfer.vo.TransferActionResult;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class TransferEffectServiceImpl implements TransferEffectService {
    private final ObjectProvider<TransferEffectServiceImpl> self;
    private final EmployeeCryptoService crypto;
    private final TransferProcessMapper processMapper;
    private final TransferOnboardingMapper onboardingMapper;
    private final TransferRegularizationMapper regularizationMapper;
    private final TransferJobChangeMapper jobMapper;
    private final TransferResignationMapper resignationMapper;
    private final TransferEffectExecutionMapper executionMapper;
    private final TransferEventOutboxMapper outboxMapper;
    private final EmployeeApplicationService employeeService;
    private final EmployeeQueryService employeeQuery;
    private final AccountLifecycleGateway accounts;
    private final AttendanceLifecycleGateway attendance;
    private final TransferNotificationGateway notifications;

    private final ObjectProvider<TransferApplicationService> transferApplicationService;
    private final ObjectMapper objectMapper;

    @Override
    public ConfirmOnboardResult confirmOnboard(Long id, LocalDate actual, String request) {
        try {
            return self.getObject().confirmOnboardTx(id, actual, request);
        } catch (RuntimeException ex) {
            persistFailureAfterRollback(id, ex);
            throw ex;
        }
    }

    @Transactional
    public ConfirmOnboardResult confirmOnboardTx(Long id, LocalDate actual, String request) {
        TransferProcess p = approved(id, TransferType.ONBOARDING);
        p.setEffectStatus(EffectStatus.PROCESSING.name());
        processMapper.updateById(p);
        TransferOnboarding f = onboardingMapper.selectOne(new LambdaQueryWrapper<TransferOnboarding>()
                .eq(TransferOnboarding::getProcessId, id));
        var created = employeeService.createEmployee(new CreateEmployeeCommand(
                f.getName(), f.getGender(), f.getPhone(), f.getEmail(), crypto.decrypt(f.getIdCard()), actual,
                f.getDepartmentId(), f.getPositionId(), f.getJobLevel(), f.getDirectReportId(), f.getWorkLocation(),
                f.getHireType(), f.getContractType(), f.getContractExpireDate(), f.getProbationRatio(),
                f.getSalaryAccountId(), f.getBaseSalary(), f.getPositionAllowance(), f.getPerformanceBase(),
                f.getSocialSecurityBase(), f.getSocialSecurityRate(), f.getHousingFundBase(), f.getHousingFundRate(),
                f.getBankAccount() == null ? null : crypto.decrypt(f.getBankAccount()), f.getBankName(),
                String.valueOf(id), p.getProcessNo(), request + "-employee"));
        recordStep(id, "EMPLOYEE_CREATE", request + "-employee", created);
        var account = accounts.create(new AccountLifecycleGateway.AccountCreateCommand(
                created.id(), created.employeeNo(), f.getPhone(), f.getEmail(), actual.atStartOfDay(),
                request + "-account"));
        if (!account.processed()) throw unavailable("账号创建失败");
        employeeService.syncAccount(new EmployeeAccountSyncCommand(created.id(), account.userId(),
                account.accountStatus(), request + "-account-sync"));
        recordStep(id, "ACCOUNT_CREATE", request + "-account", account);
        p.setEmployeeId(created.id());
        complete(p, created.organizationVersion());
        outbox(p, created.organizationVersion(), created.affectedDepartmentIds());
        try {
            notifications.send("ONBOARD_WELCOME", List.of(account.userId()), id,
                    Map.of("employeeName", f.getName(), "employeeNo", created.employeeNo()), request + "-welcome");
        } catch (RuntimeException ignored) {
            // Notification is non-core and must not roll back completed onboarding.
        }
        return new ConfirmOnboardResult(created.id(), created.employeeNo(), account.userId(), account.accountStatus(),
                true, created.organizationVersion(), "入职生效已完成，工号已生成，账号已创建", false);
    }

    @Override
    public TransferActionResult applyApproved(Long id, String request) {
        try {
            return self.getObject().applyApprovedTx(id, request);
        } catch (RuntimeException ex) {
            persistFailureAfterRollback(id, ex);
            throw ex;
        }
    }

    @Transactional
    public TransferActionResult applyApprovedTx(Long id, String request) {
        TransferProcess p = approved(id, null);
        if (p.getEffectiveDate() != null && p.getEffectiveDate().isAfter(LocalDate.now())) {
            p.setEffectStatus(EffectStatus.PENDING.name());
            processMapper.updateById(p);
            return result(p);
        }
        p.setEffectStatus(EffectStatus.PROCESSING.name());
        processMapper.updateById(p);
        switch (TransferType.valueOf(p.getTransferType())) {
            case ONBOARDING -> {
                p.setEffectStatus(EffectStatus.NOT_STARTED.name());
                processMapper.updateById(p);
                return result(p);
            }
            case REGULARIZATION -> regularize(p, request);
            case TRANSFER -> transfer(p, request);
            case RESIGNATION -> leave(p, request);
        }
        complete(p, p.getOrganizationVersion());
        return result(p);
    }

    @Override
    @Transactional
    public void prepareResignation(Long id, String request) {
        TransferProcess p = approved(id, TransferType.RESIGNATION);
        TransferResignation f = resignation(id);
        var e = employeeQuery.lifecycleSnapshot(p.getEmployeeId());
        var changed = employeeService.applyLifecycleChange(new EmployeeLifecycleChangeCommand(e.employeeId(),
                LifecycleChangeType.RESIGNATION_APPROVED, null, null, null, null, LocalDateTime.now(),
                String.valueOf(id), e.relationVersion(), null, null, request + "-pending-leave"));
        recordStep(id, "PENDING_LEAVE", request + "-pending-leave", changed);
        f.setEffectiveDepartmentId(e.departmentId());
        resignationMapper.updateById(f);
        p.setEffectStatus(EffectStatus.PENDING.name());
        processMapper.updateById(p);
    }

    @Override
    public void applyDueResignations() {
        var rows = processMapper.selectList(new LambdaQueryWrapper<TransferProcess>()
                .eq(TransferProcess::getTransferType, TransferType.RESIGNATION.name())
                .eq(TransferProcess::getStatus, TransferStatus.APPROVED.code())
                .le(TransferProcess::getEffectiveDate, LocalDate.now())
                .in(TransferProcess::getEffectStatus, EffectStatus.PENDING.name(), EffectStatus.FAILED.name()));
        rows.forEach(p -> safelyApply(p, "scheduled-resignation-"));
    }

    @Override
    public void retryFailed() {
        var rows = processMapper.selectList(new LambdaQueryWrapper<TransferProcess>()
                .eq(TransferProcess::getStatus, TransferStatus.APPROVED.code())
                .in(TransferProcess::getEffectStatus, EffectStatus.FAILED.name(), EffectStatus.PENDING.name())
                .le(TransferProcess::getEffectiveDate, LocalDate.now()));
        rows.forEach(p -> safelyApply(p, "retry-effect-"));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(Long id, RuntimeException ex) {
        TransferProcess p = processMapper.selectForUpdate(id);
        if (p == null || p.getStatus() == TransferStatus.EFFECTIVE.code()) return;
        p.setStatus(TransferStatus.APPROVED.code());
        p.setEffectStatus(EffectStatus.FAILED.name());
        p.setEffectErrorCode(ex instanceof BusinessException b ? String.valueOf(b.getCode()) : "EFFECT_FAILED");
        p.setEffectErrorMessage("生效处理失败，请重试或联系管理员");
        processMapper.updateById(p);
    }

    private void regularize(TransferProcess p, String request) {
        TransferRegularization f = regularizationMapper.selectOne(new LambdaQueryWrapper<TransferRegularization>()
                .eq(TransferRegularization::getProcessId, p.getId()));
        var e = employeeQuery.lifecycleSnapshot(p.getEmployeeId());
        if (f.getResultType() == 1) {
            var changed = employeeService.applyLifecycleChange(new EmployeeLifecycleChangeCommand(e.employeeId(),
                    LifecycleChangeType.REGULARIZATION, e.departmentId(), e.positionId(), e.jobLevel(),
                    e.directReportId(), LocalDateTime.now(), String.valueOf(p.getId()), e.relationVersion(),
                    f.getSalaryAdjustment(), f.getNewBaseSalary(), request + "-regularize"));
            p.setOrganizationVersion(changed.organizationVersion());
            recordStep(p.getId(), "REGULARIZATION", request + "-regularize", changed);
            outbox(p, changed.organizationVersion(), changed.affectedDepartmentIds());
        } else if (f.getResultType() == 2) {
            recordStep(p.getId(), "PROBATION_EXTENSION", request + "-probation-extension",
                    Map.of("extendedProbationEnd", f.getExtendedProbationEnd()));
        } else if (f.getResultType() == 3) {
            if (f.getResignationDate() == null || f.getHandoverPersonId() == null) {
                throw new BusinessException(TransferErrorCode.STATE_INVALID, "转正不通过缺少离职管理信息");
            }
            transferApplicationService.getObject().createResignationFromRegularization(
                    p.getId(), p.getEmployeeId(), f.getResignationDate(), f.getHandoverPersonId(),
                    f.getHandoverNote(), request + "-failure-resignation");
            try {
                notifications.send("REGULARIZATION_FAILED", List.of(p.getApplicantId()), p.getId(),
                        Map.of("employeeId", p.getEmployeeId()), request + "-regularization-failed");
            } catch (RuntimeException ignored) {
                // Notification retries are owned by the notification module.
            }
        }
    }

    private void transfer(TransferProcess p, String request) {
        TransferJobChange f = jobMapper.selectOne(new LambdaQueryWrapper<TransferJobChange>()
                .eq(TransferJobChange::getProcessId, p.getId()));
        var changed = employeeService.applyLifecycleChange(new EmployeeLifecycleChangeCommand(p.getEmployeeId(),
                LifecycleChangeType.TRANSFER, f.getNewDeptId(), f.getNewPositionId(), f.getNewJobLevel(),
                f.getNewReportId(), p.getEffectiveDate().atStartOfDay(), String.valueOf(p.getId()),
                f.getExpectedRelationVersion(), f.getSalaryAdjustment(), null, request + "-transfer"));
        p.setOrganizationVersion(changed.organizationVersion());
        recordStep(p.getId(), "TRANSFER", request + "-transfer", changed);
        outbox(p, changed.organizationVersion(), changed.affectedDepartmentIds());
    }

    private void leave(TransferProcess p, String request) {
        TransferResignation f = resignation(p.getId());
        var e = employeeQuery.lifecycleSnapshot(p.getEmployeeId());
        if (f.getEffectiveDepartmentId() == null) {
            f.setEffectiveDepartmentId(e.departmentId());
            resignationMapper.updateById(f);
        }
        var changed = employeeService.applyLifecycleChange(new EmployeeLifecycleChangeCommand(e.employeeId(),
                LifecycleChangeType.LEAVE, null, null, null, null, f.getResignDate().atStartOfDay(),
                String.valueOf(p.getId()), e.relationVersion(), null, null, request + "-leave"));
        recordStep(p.getId(), "EMPLOYEE_LEAVE", request + "-leave", changed);
        attendance.removeEmployee(e.employeeId(), f.getResignDate(), request + "-attendance");
        recordStep(p.getId(), "ATTENDANCE_REMOVE", request + "-attendance", Map.of("processed", true));
        var account = accounts.disable(new AccountLifecycleGateway.AccountDisableCommand(
                e.employeeId(), e.employeeNo(), "RESIGNATION", f.getResignDate().atStartOfDay(),
                request + "-account"));
        if (!account.processed()) throw unavailable("账号禁用失败");
        employeeService.syncAccount(new EmployeeAccountSyncCommand(e.employeeId(), account.userId(),
                account.accountStatus(), request + "-account-sync"));
        recordStep(p.getId(), "ACCOUNT_DISABLE", request + "-account", account);
        p.setOrganizationVersion(changed.organizationVersion());
        outbox(p, changed.organizationVersion(), changed.affectedDepartmentIds());
    }

    private TransferProcess approved(Long id, TransferType expectedType) {
        TransferProcess p = processMapper.selectForUpdate(id);
        if (p == null || p.getStatus() != TransferStatus.APPROVED.code()
                || (expectedType != null && !expectedType.name().equals(p.getTransferType()))) {
            throw new BusinessException(TransferErrorCode.STATE_INVALID, "当前流程不可执行生效");
        }
        return p;
    }

    private void complete(TransferProcess p, String organizationVersion) {
        p.setStatus(TransferStatus.EFFECTIVE.code());
        p.setEffectStatus(EffectStatus.SUCCEEDED.name());
        p.setActualEffectiveDate(LocalDateTime.now());
        p.setOrganizationVersion(organizationVersion);
        p.setEffectErrorCode(null);
        p.setEffectErrorMessage(null);
        processMapper.updateById(p);
    }

    private void recordStep(Long id, String type, String request, Object value) {
        TransferEffectExecution row = executionMapper.selectOne(new LambdaQueryWrapper<TransferEffectExecution>()
                .eq(TransferEffectExecution::getProcessId, id).eq(TransferEffectExecution::getStepType, type));
        if (row == null) {
            row = new TransferEffectExecution();
            row.setProcessId(id);
            row.setStepType(type);
            row.setRequestId(request);
            row.setAttemptCount(1);
        } else {
            row.setAttemptCount(row.getAttemptCount() + 1);
        }
        row.setStatus("SUCCEEDED");
        row.setCompletedTime(LocalDateTime.now());
        try {
            row.setResultJson(objectMapper.writeValueAsString(value));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
        if (row.getId() == null) executionMapper.insert(row); else executionMapper.updateById(row);
    }

    private void outbox(TransferProcess p, String organizationVersion, Set<Long> departments) {
        String eventId = "transfer-effective-" + p.getId();
        if (outboxMapper.selectCount(new LambdaQueryWrapper<TransferEventOutbox>()
                .eq(TransferEventOutbox::getEventId, eventId)) > 0) return;
        TransferEventOutbox event = new TransferEventOutbox();
        event.setEventId(eventId);
        event.setEventType("transfer.effective");
        event.setAggregateId(String.valueOf(p.getId()));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("eventId", eventId);
        payload.put("eventType", event.getEventType());
        payload.put("processId", p.getId());
        payload.put("processType", p.getTransferType());
        payload.put("employeeId", p.getEmployeeId());
        payload.put("effectiveTime", p.getEffectiveDate());
        payload.put("organizationVersion", organizationVersion);
        payload.put("departmentIds", departments == null ? Set.of() : departments);
        payload.put("employeeIds", Set.of(p.getEmployeeId()));
        try {
            event.setPayload(objectMapper.writeValueAsString(payload));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
        event.setStatus("PENDING");
        event.setRetryCount(0);
        outboxMapper.insert(event);
    }

    private TransferResignation resignation(Long id) {
        TransferResignation f = resignationMapper.selectOne(new LambdaQueryWrapper<TransferResignation>()
                .eq(TransferResignation::getProcessId, id));
        if (f == null) throw new BusinessException(TransferErrorCode.NOT_FOUND, "离职信息不存在");
        return f;
    }

    private TransferActionResult result(TransferProcess p) {
        return new TransferActionResult(p.getId(), p.getStatus(), TransferStatus.of(p.getStatus()).description(),
                p.getEffectStatus(), p.getVersion(), false);
    }

    private void safelyApply(TransferProcess p, String prefix) {
        try {
            applyApproved(p.getId(), prefix + p.getId());
        } catch (RuntimeException ignored) {
            // markFailed already persisted a safe retryable status.
        }
    }

    private void persistFailureAfterRollback(Long id, RuntimeException ex) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            self.getObject().markFailed(id, ex);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) self.getObject().markFailed(id, ex);
            }
        });
    }

    private BusinessException unavailable(String message) {
        return new BusinessException(TransferErrorCode.INTEGRATION_UNAVAILABLE, message);
    }
}
