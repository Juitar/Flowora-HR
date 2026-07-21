package com.flowora.hr.modules.transfer.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.employee.crypto.EmployeeCryptoService;
import com.flowora.hr.modules.employee.vo.EmployeeCreationResult;
import com.flowora.hr.modules.employee.vo.EmployeeLifecycleSnapshot;
import com.flowora.hr.modules.employee.vo.LifecycleChangeResult;
import com.flowora.hr.modules.employee.service.EmployeeApplicationService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.dto.CreateEmployeeCommand;
import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import com.flowora.hr.modules.organization.service.OrganizationApprovalQueryService;
import com.flowora.hr.modules.permission.dto.PermissionRecipientAccount;
import com.flowora.hr.modules.permission.service.PermissionRecipientQueryService;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.transfer.entity.TransferEffectExecution;
import com.flowora.hr.modules.transfer.entity.TransferJobChange;
import com.flowora.hr.modules.transfer.entity.TransferOnboarding;
import com.flowora.hr.modules.transfer.entity.TransferProcess;
import com.flowora.hr.modules.transfer.enums.EffectStatus;
import com.flowora.hr.modules.transfer.enums.TransferType;
import com.flowora.hr.modules.transfer.enums.TransferStatus;
import com.flowora.hr.modules.transfer.integration.AccountLifecycleGateway;
import com.flowora.hr.modules.transfer.integration.AttendanceLifecycleGateway;
import com.flowora.hr.modules.transfer.integration.TransferNotificationGateway;
import com.flowora.hr.modules.transfer.mapper.*;
import com.flowora.hr.modules.transfer.dto.ConfirmOnboardRequest;
import com.flowora.hr.modules.transfer.service.impl.TransferApplicationServiceImpl;
import com.flowora.hr.modules.transfer.service.impl.TransferEffectServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class TransferEffectServiceImplTest {
    @Test
    void marksRolledBackApprovalEffectAsApprovedForRetry() {
        TransferProcessMapper processMapper = mock(TransferProcessMapper.class);
        TransferProcess process = new TransferProcess();
        process.setId(1L);
        process.setStatus(TransferStatus.PENDING_APPROVAL.code());
        when(processMapper.selectForUpdate(1L)).thenReturn(process);

        TransferEffectServiceImpl service = new TransferEffectServiceImpl(
                mock(ObjectProvider.class), mock(EmployeeCryptoService.class), processMapper,
                mock(TransferOnboardingMapper.class), mock(TransferRegularizationMapper.class),
                mock(TransferJobChangeMapper.class), mock(TransferResignationMapper.class),
                mock(TransferEffectExecutionMapper.class), mock(TransferEventOutboxMapper.class),
                mock(EmployeeApplicationService.class), mock(EmployeeQueryService.class),
                mock(AccountLifecycleGateway.class), mock(AttendanceLifecycleGateway.class),
                mock(TransferNotificationGateway.class), mock(PermissionRecipientQueryService.class),
                mock(OrganizationApprovalQueryService.class), mock(UserIdentityQueryService.class),
                mock(ObjectProvider.class), new ObjectMapper());

        service.markFailed(1L, new IllegalStateException("effect failed"));

        assertEquals(TransferStatus.APPROVED.code(), process.getStatus());
        assertEquals(EffectStatus.FAILED.name(), process.getEffectStatus());
        verify(processMapper).updateById(process);
    }

    @Test
    void commitsEmployeeCoreBeforeReturningAccountProvisioningAsPending() {
        Fixture fixture = onboardingFixture();
        when(fixture.accounts.create(any())).thenThrow(new IllegalStateException("auth unavailable"));

        var result = fixture.service.confirmOnboard(1L, LocalDate.of(2026, 7, 16), "confirm-1", 3);

        assertFalse(result.accountProcessed());
        assertEquals("PENDING", result.accountStatus());
        assertNull(result.userId());
        assertEquals(TransferStatus.EFFECTIVE.code(), fixture.process.getStatus());
        assertEquals(EffectStatus.SUCCEEDED.name(), fixture.process.getEffectStatus());
        assertEquals(100L, fixture.process.getEmployeeId());
        verify(fixture.employeeService).createEmployee(any());
        var command = org.mockito.ArgumentCaptor.forClass(CreateEmployeeCommand.class);
        verify(fixture.employeeService).createEmployee(command.capture());
        assertEquals("P1", command.getValue().jobLevel());
        verify(fixture.employeeService, never()).syncAccount(any());
        verifyNoInteractions(fixture.notifications);
    }

    @Test
    void retriesAccountProvisioningWithTheSameRequestWithoutCreatingTheEmployeeAgain() {
        Fixture fixture = onboardingFixture();
        TransferEffectExecution employeeStep = new TransferEffectExecution();
        employeeStep.setProcessId(1L);
        employeeStep.setStepType("EMPLOYEE_CREATE");
        employeeStep.setRequestId("confirm-1-employee");
        when(fixture.executions.selectOne(any())).thenReturn(null, null, employeeStep, null);
        when(fixture.employeeQuery.lifecycleSnapshot(100L)).thenReturn(new EmployeeLifecycleSnapshot(
                100L, "E100", 1, 1, 10L, 20L, "P1", null,
                "Shanghai", 1, 1, LocalDate.of(2026, 7, 16), BigDecimal.TEN,
                "13800000000", "employee@example.com"));
        when(fixture.accounts.create(any()))
                .thenReturn(new AccountLifecycleGateway.AccountResult(null, "PENDING", 0,
                        false, false, "temporarily unavailable"))
                .thenReturn(new AccountLifecycleGateway.AccountResult(200L, "ACTIVE", 1,
                        true, true, null));

        var first = fixture.service.confirmOnboard(1L, LocalDate.of(2026, 7, 16), "confirm-1", 3);
        var second = fixture.service.confirmOnboard(1L, LocalDate.of(2026, 7, 16), "confirm-1", 3);

        assertFalse(first.accountProcessed());
        assertTrue(second.accountProcessed());
        assertEquals(200L, second.userId());
        verify(fixture.employeeService, times(1)).createEmployee(any());
        verify(fixture.employeeService).syncAccount(any());
        verify(fixture.accounts, times(2)).create(any());
        verify(fixture.notifications).send(eq("ONBOARD_WELCOME"), eq(java.util.List.of(200L)),
                eq(1L), anyMap(), eq("confirm-1-welcome"));
        verify(fixture.notifications).send(eq("ONBOARD_CONFIRM"), eq(List.of(300L, 400L)),
                eq(1L), anyMap(), eq("confirm-1-confirm-notice"));
    }

    @Test
    void scheduledRetryRecoversAMissingAccountStepAndSendsTheWelcomeNotification() {
        Fixture fixture = onboardingFixture();
        fixture.process.setStatus(TransferStatus.EFFECTIVE.code());
        fixture.process.setEmployeeId(100L);
        fixture.process.setOrganizationVersion("org-2");
        when(fixture.processes.selectList(any())).thenReturn(List.of(), List.of(fixture.process));
        when(fixture.processes.selectById(1L)).thenReturn(fixture.process);

        TransferEffectExecution employeeStep = new TransferEffectExecution();
        employeeStep.setProcessId(1L);
        employeeStep.setStepType("EMPLOYEE_CREATE");
        employeeStep.setStatus("SUCCEEDED");
        employeeStep.setRequestId("confirm-1-employee");
        TransferEffectExecution failedAccountStep = new TransferEffectExecution();
        failedAccountStep.setId(9L);
        failedAccountStep.setProcessId(1L);
        failedAccountStep.setStepType("ACCOUNT_CREATE");
        failedAccountStep.setStatus("FAILED");
        failedAccountStep.setRequestId("confirm-1-account");
        failedAccountStep.setAttemptCount(1);
        failedAccountStep.setNextRetryTime(LocalDateTime.now().minusMinutes(1));
        when(fixture.executions.selectOne(any()))
                .thenReturn(null, employeeStep, failedAccountStep, failedAccountStep);
        when(fixture.executions.selectList(any())).thenReturn(List.of(failedAccountStep));
        when(fixture.employeeQuery.lifecycleSnapshot(100L)).thenReturn(new EmployeeLifecycleSnapshot(
                100L, "E100", 1, 1, 10L, 20L, "P1", null,
                "Shanghai", 1, 1, LocalDate.of(2026, 7, 16), BigDecimal.TEN,
                "13800000000", "employee@example.com"));
        when(fixture.accounts.create(any())).thenReturn(new AccountLifecycleGateway.AccountResult(
                200L, "PASSWORD_EXPIRED", 1, true, false, null));

        fixture.service.retryFailed();

        verify(fixture.employeeService).syncAccount(any());
        verify(fixture.notifications).send(eq("ONBOARD_WELCOME"), eq(List.of(200L)), eq(1L),
                anyMap(), eq("confirm-1-welcome"));
        assertEquals("SUCCEEDED", failedAccountStep.getStatus());
        assertNull(failedAccountStep.getErrorCode());
        assertNull(failedAccountStep.getNextRetryTime());
    }

    @Test
    void sendsRegularizationReminderToTheHrWhoOwnsTheOnboardingProcess() {
        Fixture fixture = onboardingFixture();
        fixture.process.setStatus(TransferStatus.EFFECTIVE.code());
        fixture.process.setEmployeeId(100L);
        fixture.process.setApplicantId(300L);
        when(fixture.processes.selectList(any())).thenReturn(List.of(fixture.process));
        when(fixture.employeeQuery.lifecycleSnapshot(100L)).thenReturn(new EmployeeLifecycleSnapshot(
                100L, "E100", 1, 1, 10L, 20L, "P1", null,
                "Shanghai", 1, 1, LocalDate.now().plusDays(7).minusMonths(3), BigDecimal.TEN,
                "13800000000", "employee@example.com"));
        when(fixture.employeeQuery.batchSummaries(eq(List.of(100L)), any())).thenReturn(Map.of(100L,
                new EmployeeSummary(100L, "E100", "Employee", 10L, 20L, "Engineer", "P1", "PROBATION", LocalDate.now(), 1L)));
        when(fixture.regularizations.selectList(any())).thenReturn(List.of());

        fixture.service.sendRegularizationReminders();

        verify(fixture.notifications).send(eq("REGULARIZATION_REMINDER"), eq(List.of(300L)), eq(1L),
                argThat(values -> values.get("employeeName").equals("Employee")
                        && values.get("probationEndDate").equals(LocalDate.now().plusDays(7))),
                eq("regularization-reminder-1-" + LocalDate.now().plusDays(7)));
    }

    @Test
    void sendsTransferEffectiveNoticeToEmployeeAndBothDepartmentManagers() {
        Fixture fixture = onboardingFixture();
        fixture.process.setTransferType(TransferType.TRANSFER.name());
        fixture.process.setStatus(TransferStatus.APPROVED.code());
        fixture.process.setEmployeeId(100L);
        fixture.process.setEffectiveDate(LocalDate.now());
        when(fixture.processes.selectById(1L)).thenReturn(fixture.process);
        TransferJobChange form = new TransferJobChange();
        form.setProcessId(1L);
        form.setOldDeptId(10L);
        form.setNewDeptId(20L);
        form.setNewPositionId(21L);
        form.setNewJobLevel("P2");
        form.setExpectedRelationVersion(1);
        when(fixture.jobs.selectOne(any())).thenReturn(form);
        when(fixture.employeeService.applyLifecycleChange(any())).thenReturn(new LifecycleChangeResult(
                100L, "REGULAR", 2, 2, "org-3", Set.of(10L, 20L), "1", "transfer-1-transfer"));
        when(fixture.identities.findActiveByEmployeeId(100L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(200L, 100L, "Employee")));
        when(fixture.organizations.departmentManager(10L)).thenReturn(
                new OrganizationApprovalQueryService.DepartmentManagerRef(10L, 1000L));
        when(fixture.organizations.departmentManager(20L)).thenReturn(
                new OrganizationApprovalQueryService.DepartmentManagerRef(20L, 2000L));
        when(fixture.identities.findActiveByEmployeeId(1000L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(300L, 1000L, "Old manager")));
        when(fixture.identities.findActiveByEmployeeId(2000L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(400L, 2000L, "New manager")));
        when(fixture.employeeQuery.batchSummaries(eq(List.of(100L)), any())).thenReturn(Map.of(100L,
                new EmployeeSummary(100L, "E100", "Employee", 20L, 21L, "Engineer", "P2", "REGULAR", LocalDate.now(), 1L)));

        fixture.service.applyApproved(1L, "transfer-1");

        verify(fixture.notifications).send(eq("TRANSFER_NOTIFY"), eq(Set.of(200L, 300L, 400L)), eq(1L),
                anyMap(), eq("transfer-1-transfer-notify"));
    }

    @Test
    void keepsOnlyTheEmployeeCoreMethodTransactional() throws Exception {
        assertThat(TransferEffectServiceImpl.class.getMethod("confirmOnboard", Long.class,
                LocalDate.class, String.class, Integer.class).getAnnotation(Transactional.class)).isNull();
        assertThat(TransferEffectServiceImpl.class.getMethod("confirmOnboardTx", Long.class,
                LocalDate.class, String.class, Integer.class).getAnnotation(Transactional.class)).isNotNull();
        assertThat(TransferApplicationServiceImpl.class.getMethod("confirmOnboard", Long.class,
                ConfirmOnboardRequest.class).getAnnotation(Transactional.class)).isNull();
    }

    @SuppressWarnings("unchecked")
    private Fixture onboardingFixture() {
        ObjectProvider<TransferEffectServiceImpl> self = mock(ObjectProvider.class);
        EmployeeCryptoService crypto = mock(EmployeeCryptoService.class);
        TransferProcessMapper processes = mock(TransferProcessMapper.class);
        TransferOnboardingMapper onboarding = mock(TransferOnboardingMapper.class);
        TransferRegularizationMapper regularizations = mock(TransferRegularizationMapper.class);
        TransferJobChangeMapper jobs = mock(TransferJobChangeMapper.class);
        TransferEffectExecutionMapper executions = mock(TransferEffectExecutionMapper.class);
        TransferEventOutboxMapper outbox = mock(TransferEventOutboxMapper.class);
        EmployeeApplicationService employees = mock(EmployeeApplicationService.class);
        EmployeeQueryService employeeQuery = mock(EmployeeQueryService.class);
        AccountLifecycleGateway accounts = mock(AccountLifecycleGateway.class);
        TransferNotificationGateway notifications = mock(TransferNotificationGateway.class);
        PermissionRecipientQueryService permissionRecipients = mock(PermissionRecipientQueryService.class);
        OrganizationApprovalQueryService organizations = mock(OrganizationApprovalQueryService.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        TransferEffectServiceImpl service = new TransferEffectServiceImpl(
                self, crypto, processes, onboarding, regularizations,
                jobs, mock(TransferResignationMapper.class), executions,
                outbox, employees, employeeQuery, accounts, mock(AttendanceLifecycleGateway.class),
                notifications, permissionRecipients, organizations, identities,
                mock(ObjectProvider.class), new ObjectMapper().findAndRegisterModules());
        when(self.getObject()).thenReturn(service);
        when(permissionRecipients.findByRoleCode("HR_SPECIALIST")).thenReturn(List.of(
                new PermissionRecipientAccount(300L, "hr@example.com", null, "ACTIVE")));
        when(organizations.departmentManager(10L)).thenReturn(
                new OrganizationApprovalQueryService.DepartmentManagerRef(10L, 1000L));
        when(identities.findActiveByEmployeeId(1000L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(400L, 1000L, "Manager")));

        TransferProcess process = new TransferProcess();
        process.setId(1L);
        process.setProcessNo("TR-001");
        process.setTransferType(TransferType.ONBOARDING.name());
        process.setStatus(TransferStatus.APPROVED.code());
        process.setVersion(3);
        process.setEffectiveDate(LocalDate.of(2026, 7, 16));
        when(processes.selectForUpdate(1L)).thenReturn(process);

        TransferOnboarding form = new TransferOnboarding();
        form.setProcessId(1L);
        form.setName("Employee");
        form.setGender(1);
        form.setPhone("13800000000");
        form.setEmail("employee@example.com");
        form.setIdCard("encrypted-id");
        form.setDepartmentId(10L);
        form.setPositionId(20L);
        form.setJobLevel("P1");
        form.setProbationMonths(3);
        form.setContractType(2);
        form.setBaseSalary(BigDecimal.TEN);
        when(onboarding.selectOne(any())).thenReturn(form);
        when(crypto.decrypt("encrypted-id")).thenReturn("ID-CARD");
        when(employees.createEmployee(any())).thenReturn(new EmployeeCreationResult(
                100L, "E100", 1, 1, "org-2", Set.of(10L), "confirm-1-employee", false));

        return new Fixture(service, process, processes, regularizations, jobs, executions, employees,
                employeeQuery, accounts, notifications, organizations, identities);
    }

    private record Fixture(TransferEffectServiceImpl service, TransferProcess process,
                           TransferProcessMapper processes, TransferRegularizationMapper regularizations,
                           TransferJobChangeMapper jobs,
                           TransferEffectExecutionMapper executions,
                           EmployeeApplicationService employeeService,
                           EmployeeQueryService employeeQuery,
                           AccountLifecycleGateway accounts,
                           TransferNotificationGateway notifications,
                           OrganizationApprovalQueryService organizations,
                           UserIdentityQueryService identities) {
    }
}
