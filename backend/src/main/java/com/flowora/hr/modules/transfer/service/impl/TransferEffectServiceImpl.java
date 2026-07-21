package com.flowora.hr.modules.transfer.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.employee.crypto.EmployeeCryptoService;
import com.flowora.hr.modules.employee.dto.CreateEmployeeCommand;
import com.flowora.hr.modules.employee.dto.EmployeeAccountSyncCommand;
import com.flowora.hr.modules.employee.dto.EmployeeLifecycleChangeCommand;
import com.flowora.hr.modules.employee.enums.LifecycleChangeType;
import com.flowora.hr.modules.employee.service.EmployeeApplicationService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.organization.service.OrganizationApprovalQueryService;
import com.flowora.hr.modules.permission.service.PermissionRecipientQueryService;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
    private static final Logger LOG = LoggerFactory.getLogger(TransferEffectServiceImpl.class);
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
    private final PermissionRecipientQueryService permissionRecipients;
    private final OrganizationApprovalQueryService organizations;
    private final UserIdentityQueryService identities;

    private final ObjectProvider<TransferApplicationService> transferApplicationService;
    private final ObjectMapper objectMapper;

    @Override
    public ConfirmOnboardResult confirmOnboard(Long id, LocalDate actual, String request, Integer expectedVersion) {
        OnboardingCoreResult core;
        try {
            core = self.getObject().confirmOnboardTx(id, actual, request, expectedVersion);
        } catch (RuntimeException ex) {
            persistFailureAfterRollback(id, ex);
            throw ex;
        }
        return provisionAccount(core, request);
    }

    @Transactional
    public OnboardingCoreResult confirmOnboardTx(Long id, LocalDate actual, String request,
                                                 Integer expectedVersion) {
        TransferProcess p = processMapper.selectForUpdate(id);
        if (p == null || !TransferType.ONBOARDING.name().equals(p.getTransferType())) {
            throw new BusinessException(TransferErrorCode.STATE_INVALID, "当前流程不可确认入职");
        }
        if (p.getStatus() == TransferStatus.EFFECTIVE.code() && p.getEmployeeId() != null) {
            TransferEffectExecution employeeStep = executionMapper.selectOne(
                    new LambdaQueryWrapper<TransferEffectExecution>()
                            .eq(TransferEffectExecution::getProcessId, id)
                            .eq(TransferEffectExecution::getStepType, "EMPLOYEE_CREATE")
                            .eq(TransferEffectExecution::getRequestId, request + "-employee"));
            if (employeeStep == null) {
                throw new BusinessException(TransferErrorCode.REQUEST_REPLAY_CONFLICT,
                        "该入职流程已由其他请求完成");
            }
            TransferOnboarding form = onboarding(id);
            var employee = employeeQuery.lifecycleSnapshot(p.getEmployeeId());
            return new OnboardingCoreResult(id, employee.employeeId(), employee.employeeNo(),
                    p.getOrganizationVersion(), form.getName(), form.getPhone(), form.getEmail(), form.getDepartmentId(),
                    employee.hireDate());
        }
        if (p.getStatus() != TransferStatus.APPROVED.code()) {
            throw new BusinessException(TransferErrorCode.STATE_INVALID, "当前流程不可确认入职");
        }
        if (!Objects.equals(p.getVersion(), expectedVersion)) {
            throw new BusinessException(TransferErrorCode.VERSION_CONFLICT, "流程版本已变化，请刷新后重试");
        }
        p.setEffectStatus(EffectStatus.PROCESSING.name());
        processMapper.updateById(p);
        TransferOnboarding f = onboarding(id);
        var created = employeeService.createEmployee(new CreateEmployeeCommand(
                f.getName(), f.getGender(), f.getPhone(), f.getEmail(), crypto.decrypt(f.getIdCard()), actual,
                f.getDepartmentId(), f.getPositionId(), f.getJobLevel(), f.getDirectReportId(), f.getWorkLocation(),
                f.getHireType(), f.getContractType(), f.getContractExpireDate(), f.getProbationRatio(),
                f.getSalaryAccountId(), f.getBaseSalary(), f.getPositionAllowance(), f.getPerformanceBase(),
                f.getSocialSecurityBase(), f.getSocialSecurityRate(), f.getHousingFundBase(), f.getHousingFundRate(),
                f.getBankAccount() == null ? null : crypto.decrypt(f.getBankAccount()), f.getBankName(),
                String.valueOf(id), p.getProcessNo(), request + "-employee"));
        recordStep(id, "EMPLOYEE_CREATE", request + "-employee", created);
        p.setEmployeeId(created.id());
        complete(p, created.organizationVersion());
        outbox(p, created.organizationVersion(), created.affectedDepartmentIds());
        return new OnboardingCoreResult(id, created.id(), created.employeeNo(), created.organizationVersion(),
                f.getName(), f.getPhone(), f.getEmail(), f.getDepartmentId(), actual);
    }

    private ConfirmOnboardResult provisionAccount(OnboardingCoreResult core, String request) {
        AccountLifecycleGateway.AccountResult account;
        try {
            account = accounts.create(new AccountLifecycleGateway.AccountCreateCommand(
                    core.employeeId(), core.employeeNo(), core.phone(), core.email(),
                    core.actualHireDate().atStartOfDay(), request + "-account"));
        } catch (RuntimeException exception) {
            persistAccountFailure(core.processId(), request, exceptionCode(exception),
                    failureMessage(exception));
            LOG.warn("入职账号创建待补偿，processId={}, employeeId={}, requestId={}, errorCode={}, failureType={}",
                    core.processId(), core.employeeId(), request + "-account", exceptionCode(exception),
                    exception.getClass().getSimpleName());
            return accountPending(core, null, "PENDING");
        }
        if (!account.processed()) {
            persistAccountFailure(core.processId(), request, "ACCOUNT_NOT_PROCESSED", account.failureReason());
            return accountPending(core, account.userId(), account.accountStatus());
        }
        try {
            self.getObject().finalizeOnboardingAccount(core.processId(), core.employeeId(), account, request);
        } catch (RuntimeException exception) {
            persistAccountFailure(core.processId(), request, exceptionCode(exception),
                    failureMessage(exception));
            LOG.warn("入职账号绑定待补偿，processId={}, employeeId={}, requestId={}, errorCode={}, failureType={}",
                    core.processId(), core.employeeId(), request + "-account", exceptionCode(exception),
                    exception.getClass().getSimpleName());
            return accountPending(core, account.userId(), account.accountStatus());
        }
        try {
            notifications.send("ONBOARD_WELCOME", List.of(account.userId()), core.processId(),
                    Map.of("employeeName", core.employeeName(), "employeeNo", core.employeeNo()),
                    request + "-welcome");
        } catch (RuntimeException exception) {
            LOG.warn("入职欢迎通知发送失败，employeeId={}, failureType={}",
                    core.employeeId(), exception.getClass().getSimpleName());
        }
        try {
            notifications.send("ONBOARD_CONFIRM", onboardingConfirmationRecipients(core.departmentId()),
                    core.processId(), Map.of("employeeName", core.employeeName(), "employeeNo", core.employeeNo()),
                    request + "-confirm-notice");
        } catch (RuntimeException exception) {
            LOG.warn("入职确认通知发送失败，employeeId={}, failureType={}",
                    core.employeeId(), exception.getClass().getSimpleName());
        }
        return new ConfirmOnboardResult(core.employeeId(), core.employeeNo(), account.userId(),
                account.accountStatus(), true, core.organizationVersion(),
                "入职生效已完成，工号已生成，账号已创建", false);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void finalizeOnboardingAccount(Long processId, Long employeeId,
                                          AccountLifecycleGateway.AccountResult account, String request) {
        employeeService.syncAccount(new EmployeeAccountSyncCommand(employeeId, account.userId(),
                account.accountStatus(), request + "-account-sync"));
        recordStep(processId, "ACCOUNT_CREATE", request + "-account", account);
    }

    private ConfirmOnboardResult accountPending(OnboardingCoreResult core, Long userId, String accountStatus) {
        return new ConfirmOnboardResult(core.employeeId(), core.employeeNo(), userId,
                accountStatus == null ? "PENDING" : accountStatus, false, core.organizationVersion(),
                "入职生效已完成，账号开通待处理", false);
    }

    private void persistAccountFailure(Long processId, String request, String errorCode, String errorMessage) {
        try {
            self.getObject().recordAccountFailure(processId, request + "-account", errorCode, errorMessage);
        } catch (RuntimeException persistenceFailure) {
            LOG.error("入职账号失败记录持久化失败，processId={}, requestId={}, failureType={}",
                    processId, request + "-account", persistenceFailure.getClass().getSimpleName());
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordAccountFailure(Long processId, String requestId, String errorCode, String errorMessage) {
        TransferEffectExecution row = executionMapper.selectOne(new LambdaQueryWrapper<TransferEffectExecution>()
                .eq(TransferEffectExecution::getProcessId, processId)
                .eq(TransferEffectExecution::getStepType, "ACCOUNT_CREATE"));
        if (row == null) {
            row = new TransferEffectExecution();
            row.setProcessId(processId);
            row.setStepType("ACCOUNT_CREATE");
            row.setRequestId(requestId);
            row.setAttemptCount(0);
        }
        row.setStatus("FAILED");
        int attemptCount = Objects.requireNonNullElse(row.getAttemptCount(), 0) + 1;
        row.setAttemptCount(attemptCount);
        row.setErrorCode(limit(errorCode, 32));
        row.setErrorMessage(limit(errorMessage, 256));
        row.setNextRetryTime(LocalDateTime.now().plusMinutes(Math.min(1L << Math.min(attemptCount - 1, 6), 60)));
        row.setCompletedTime(null);
        if (row.getId() == null) executionMapper.insert(row); else executionMapper.updateById(row);
    }

    @Override
    public TransferActionResult applyApproved(Long id, String request) {
        TransferActionResult result;
        try {
            result = self.getObject().applyApprovedTx(id, request);
        } catch (RuntimeException ex) {
            persistFailureAfterRollback(id, ex);
            throw ex;
        }
        notifyTransferEffectiveAfterCommit(id, request, result);
        return result;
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
    public void sendRegularizationReminders() {
        LocalDate reminderDate = LocalDate.now().plusDays(7);
        for (TransferProcess onboardingProcess : processMapper.selectList(new LambdaQueryWrapper<TransferProcess>()
                .eq(TransferProcess::getTransferType, TransferType.ONBOARDING.name())
                .eq(TransferProcess::getStatus, TransferStatus.EFFECTIVE.code()))) {
            try {
                sendRegularizationReminder(onboardingProcess, reminderDate);
            } catch (RuntimeException exception) {
                LOG.warn("转正提醒处理失败，processId={}, failureType={}",
                        onboardingProcess.getId(), exception.getClass().getSimpleName());
            }
        }
    }

    private void sendRegularizationReminder(TransferProcess onboardingProcess, LocalDate reminderDate) {
        if (onboardingProcess.getEmployeeId() == null || onboardingProcess.getApplicantId() == null) return;
        var employee = employeeQuery.lifecycleSnapshot(onboardingProcess.getEmployeeId());
        if (employee.status() != 1 || hasPendingRegularization(onboardingProcess.getEmployeeId())) return;
        TransferOnboarding form = onboarding(onboardingProcess.getId());
        LocalDate probationEnd = latestProbationEnd(onboardingProcess.getEmployeeId(),
                employee.hireDate().plusMonths(form.getProbationMonths()));
        if (!probationEnd.equals(reminderDate)) return;
        String employeeName = employeeQuery.batchSummaries(List.of(employee.employeeId()), LocalDateTime.now())
                .values().stream().findFirst().map(summary -> summary.name()).orElse(employee.employeeNo());
        notifications.send("REGULARIZATION_REMINDER", List.of(onboardingProcess.getApplicantId()),
                onboardingProcess.getId(),
                Map.of("employeeName", employeeName, "probationEndDate", probationEnd),
                "regularization-reminder-" + onboardingProcess.getId() + "-" + probationEnd);
    }

    @Override
    public void retryFailed() {
        var rows = processMapper.selectList(new LambdaQueryWrapper<TransferProcess>()
                .eq(TransferProcess::getStatus, TransferStatus.APPROVED.code())
                .in(TransferProcess::getEffectStatus, EffectStatus.FAILED.name(), EffectStatus.PENDING.name())
                .le(TransferProcess::getEffectiveDate, LocalDate.now()));
        rows.forEach(p -> safelyApply(p, "retry-effect-"));
        recoverMissingOnboardingAccountSteps();
        retryFailedOnboardingAccounts();
    }

    private void recoverMissingOnboardingAccountSteps() {
        var processes = processMapper.selectList(new LambdaQueryWrapper<TransferProcess>()
                .eq(TransferProcess::getTransferType, TransferType.ONBOARDING.name())
                .eq(TransferProcess::getStatus, TransferStatus.EFFECTIVE.code())
                .isNotNull(TransferProcess::getEmployeeId));
        for (TransferProcess process : processes) {
            TransferEffectExecution accountStep = executionMapper.selectOne(
                    new LambdaQueryWrapper<TransferEffectExecution>()
                            .eq(TransferEffectExecution::getProcessId, process.getId())
                            .eq(TransferEffectExecution::getStepType, "ACCOUNT_CREATE"));
            if (accountStep != null) continue;
            TransferEffectExecution employeeStep = executionMapper.selectOne(
                    new LambdaQueryWrapper<TransferEffectExecution>()
                            .eq(TransferEffectExecution::getProcessId, process.getId())
                            .eq(TransferEffectExecution::getStepType, "EMPLOYEE_CREATE")
                            .eq(TransferEffectExecution::getStatus, "SUCCEEDED"));
            if (employeeStep == null) continue;
            String request = employeeRequestBase(employeeStep.getRequestId());
            persistAccountFailure(process.getId(), request, "ACCOUNT_CREATE_MISSING",
                    "Account step was not completed after employee creation");
        }
    }

    private void retryFailedOnboardingAccounts() {
        var rows = executionMapper.selectList(new LambdaQueryWrapper<TransferEffectExecution>()
                .eq(TransferEffectExecution::getStepType, "ACCOUNT_CREATE")
                .eq(TransferEffectExecution::getStatus, "FAILED")
                .le(TransferEffectExecution::getNextRetryTime, LocalDateTime.now()));
        for (TransferEffectExecution execution : rows) {
            try {
                retryOnboardingAccount(execution);
            } catch (RuntimeException exception) {
                persistAccountFailure(execution.getProcessId(), accountRequestBase(execution.getRequestId()),
                        exceptionCode(exception), failureMessage(exception));
            }
        }
    }

    private void retryOnboardingAccount(TransferEffectExecution execution) {
        TransferProcess process = processMapper.selectById(execution.getProcessId());
        if (process == null || process.getStatus() != TransferStatus.EFFECTIVE.code()
                || !TransferType.ONBOARDING.name().equals(process.getTransferType())
                || process.getEmployeeId() == null) return;
        TransferOnboarding form = onboarding(process.getId());
        var employee = employeeQuery.lifecycleSnapshot(process.getEmployeeId());
        OnboardingCoreResult core = new OnboardingCoreResult(process.getId(), employee.employeeId(),
                employee.employeeNo(), process.getOrganizationVersion(), form.getName(), form.getPhone(),
                form.getEmail(), form.getDepartmentId(), employee.hireDate());
        provisionAccount(core, accountRequestBase(execution.getRequestId()));
    }

    private String accountRequestBase(String requestId) {
        return requestId != null && requestId.endsWith("-account")
                ? requestId.substring(0, requestId.length() - "-account".length()) : requestId;
    }

    private String employeeRequestBase(String requestId) {
        return requestId != null && requestId.endsWith("-employee")
                ? requestId.substring(0, requestId.length() - "-employee".length()) : requestId;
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

    private void notifyTransferEffectiveAfterCommit(Long processId, String request, TransferActionResult result) {
        if (result.status() != TransferStatus.EFFECTIVE.code()) return;
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            safelyNotifyTransferEffective(processId, request);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                safelyNotifyTransferEffective(processId, request);
            }
        });
    }

    private void safelyNotifyTransferEffective(Long processId, String request) {
        try {
            notifyTransferEffective(processId, request);
        } catch (RuntimeException exception) {
            LOG.warn("调岗生效通知处理失败，processId={}, failureType={}",
                    processId, exception.getClass().getSimpleName());
        }
    }

    private void notifyTransferEffective(Long processId, String request) {
        TransferProcess process = processMapper.selectById(processId);
        if (process == null || !TransferType.TRANSFER.name().equals(process.getTransferType())) return;
        TransferJobChange form = jobMapper.selectOne(new LambdaQueryWrapper<TransferJobChange>()
                .eq(TransferJobChange::getProcessId, processId));
        if (form == null) return;
        LinkedHashSet<Long> recipients = new LinkedHashSet<>();
        identities.findActiveByEmployeeId(process.getEmployeeId()).map(UserIdentityQueryService.UserIdentity::userId)
                .ifPresent(recipients::add);
        departmentManagerUserId(form.getOldDeptId()).ifPresent(recipients::add);
        departmentManagerUserId(form.getNewDeptId()).ifPresent(recipients::add);
        String employeeName = employeeQuery.batchSummaries(List.of(process.getEmployeeId()), LocalDateTime.now())
                .values().stream().findFirst().map(summary -> summary.name()).orElse(String.valueOf(process.getEmployeeId()));
        notifications.send("TRANSFER_NOTIFY", recipients, processId,
                Map.of("employeeName", employeeName, "effectiveDate", process.getEffectiveDate()),
                request + "-transfer-notify");
    }

    private List<Long> onboardingConfirmationRecipients(Long departmentId) {
        LinkedHashSet<Long> recipients = new LinkedHashSet<>();
        permissionRecipients.findByRoleCode("HR_SPECIALIST").forEach(account -> recipients.add(account.userId()));
        departmentManagerUserId(departmentId).ifPresent(recipients::add);
        return List.copyOf(recipients);
    }

    private Optional<Long> departmentManagerUserId(Long departmentId) {
        if (departmentId == null) return Optional.empty();
        OrganizationApprovalQueryService.DepartmentManagerRef manager = organizations.departmentManager(departmentId);
        if (manager == null) return Optional.empty();
        Long managerEmployeeId = manager.managerEmployeeId();
        return identities.findActiveByEmployeeId(managerEmployeeId).map(UserIdentityQueryService.UserIdentity::userId);
    }

    private boolean hasPendingRegularization(Long employeeId) {
        for (TransferRegularization form : regularizationMapper.selectList(
                new LambdaQueryWrapper<TransferRegularization>().eq(TransferRegularization::getEmployeeId, employeeId))) {
            TransferProcess process = processMapper.selectById(form.getProcessId());
            if (process != null && (process.getStatus() == TransferStatus.DRAFT.code()
                    || process.getStatus() == TransferStatus.PENDING_APPROVAL.code()
                    || process.getStatus() == TransferStatus.APPROVED.code())) return true;
        }
        return false;
    }

    private LocalDate latestProbationEnd(Long employeeId, LocalDate originalEnd) {
        LocalDate latest = originalEnd;
        for (TransferRegularization form : regularizationMapper.selectList(
                new LambdaQueryWrapper<TransferRegularization>().eq(TransferRegularization::getEmployeeId, employeeId)
                        .eq(TransferRegularization::getResultType, 2))) {
            TransferProcess process = processMapper.selectById(form.getProcessId());
            if (process != null && process.getStatus() == TransferStatus.EFFECTIVE.code()
                    && form.getExtendedProbationEnd() != null && form.getExtendedProbationEnd().isAfter(latest)) {
                latest = form.getExtendedProbationEnd();
            }
        }
        return latest;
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
        row.setErrorCode(null);
        row.setErrorMessage(null);
        row.setNextRetryTime(null);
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

    private TransferOnboarding onboarding(Long id) {
        TransferOnboarding form = onboardingMapper.selectOne(new LambdaQueryWrapper<TransferOnboarding>()
                .eq(TransferOnboarding::getProcessId, id));
        if (form == null) throw new BusinessException(TransferErrorCode.NOT_FOUND, "入职信息不存在");
        return form;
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

    private String exceptionCode(RuntimeException exception) {
        return exception instanceof BusinessException business
                ? String.valueOf(business.getCode()) : "ACCOUNT_CREATE_FAILED";
    }

    private String failureMessage(RuntimeException exception) {
        return exception instanceof BusinessException && exception.getMessage() != null
                ? exception.getMessage() : exception.getClass().getSimpleName();
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.isBlank()) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    public record OnboardingCoreResult(Long processId, Long employeeId, String employeeNo,
                                       String organizationVersion, String employeeName,
                                       String phone, String email, Long departmentId, LocalDate actualHireDate) {
    }
}
