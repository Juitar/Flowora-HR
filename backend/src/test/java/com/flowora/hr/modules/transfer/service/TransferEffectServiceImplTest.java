package com.flowora.hr.modules.transfer.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.employee.crypto.EmployeeCryptoService;
import com.flowora.hr.modules.employee.vo.EmployeeCreationResult;
import com.flowora.hr.modules.employee.vo.EmployeeLifecycleSnapshot;
import com.flowora.hr.modules.employee.service.EmployeeApplicationService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.transfer.entity.TransferEffectExecution;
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
                mock(TransferNotificationGateway.class), mock(ObjectProvider.class), new ObjectMapper());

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
        when(fixture.executions.selectOne(any())).thenReturn(null, employeeStep, null);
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
        TransferEffectExecutionMapper executions = mock(TransferEffectExecutionMapper.class);
        TransferEventOutboxMapper outbox = mock(TransferEventOutboxMapper.class);
        EmployeeApplicationService employees = mock(EmployeeApplicationService.class);
        EmployeeQueryService employeeQuery = mock(EmployeeQueryService.class);
        AccountLifecycleGateway accounts = mock(AccountLifecycleGateway.class);
        TransferNotificationGateway notifications = mock(TransferNotificationGateway.class);
        TransferEffectServiceImpl service = new TransferEffectServiceImpl(
                self, crypto, processes, onboarding, mock(TransferRegularizationMapper.class),
                mock(TransferJobChangeMapper.class), mock(TransferResignationMapper.class), executions,
                outbox, employees, employeeQuery, accounts, mock(AttendanceLifecycleGateway.class),
                notifications, mock(ObjectProvider.class), new ObjectMapper().findAndRegisterModules());
        when(self.getObject()).thenReturn(service);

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
        form.setContractType(2);
        form.setBaseSalary(BigDecimal.TEN);
        when(onboarding.selectOne(any())).thenReturn(form);
        when(crypto.decrypt("encrypted-id")).thenReturn("ID-CARD");
        when(employees.createEmployee(any())).thenReturn(new EmployeeCreationResult(
                100L, "E100", 1, 1, "org-2", Set.of(10L), "confirm-1-employee", false));

        return new Fixture(service, process, executions, employees, employeeQuery, accounts, notifications);
    }

    private record Fixture(TransferEffectServiceImpl service, TransferProcess process,
                           TransferEffectExecutionMapper executions,
                           EmployeeApplicationService employeeService,
                           EmployeeQueryService employeeQuery,
                           AccountLifecycleGateway accounts,
                           TransferNotificationGateway notifications) {
    }
}
