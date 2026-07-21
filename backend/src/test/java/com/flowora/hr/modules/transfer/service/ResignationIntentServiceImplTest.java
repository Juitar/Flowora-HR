package com.flowora.hr.modules.transfer.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import com.flowora.hr.modules.transfer.dto.RejectIntentRequest;
import com.flowora.hr.modules.transfer.dto.ConvertResignationIntentRequest;
import com.flowora.hr.modules.transfer.entity.EmployeeResignationIntent;
import com.flowora.hr.modules.transfer.entity.TransferProcess;
import com.flowora.hr.modules.transfer.enums.ResignationIntentStatus;
import com.flowora.hr.modules.transfer.enums.TransferStatus;
import com.flowora.hr.modules.transfer.integration.TransferActorProvider;
import com.flowora.hr.modules.transfer.integration.TransferAuditGateway;
import com.flowora.hr.modules.transfer.mapper.EmployeeResignationIntentMapper;
import com.flowora.hr.modules.transfer.mapper.TransferOperationRecordMapper;
import com.flowora.hr.modules.transfer.mapper.TransferProcessMapper;
import com.flowora.hr.modules.transfer.service.impl.ResignationIntentServiceImpl;
import com.flowora.hr.modules.transfer.dto.CreateResignationRequest;
import com.flowora.hr.modules.transfer.vo.TransferCreateResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ResignationIntentServiceImplTest {
    @Mock private EmployeeResignationIntentMapper mapper;
    @Mock private TransferProcessMapper processMapper;
    @Mock private TransferOperationRecordMapper operationMapper;
    @Mock private TransferNumberService numberService;
    @Mock private TransferApplicationService transferService;
    @Mock private EmployeeQueryService employeeQuery;
    @Mock private CeoEmploymentGuard ceoEmploymentGuard;
    @Mock private ResignationPendingTaskGuard resignationPendingTaskGuard;
    @Mock private TransferActorProvider actor;
    @Mock private TransferAuditGateway audit;
    @Mock private ObjectMapper objectMapper;
    @InjectMocks private ResignationIntentServiceImpl service;

    @Test
    void pendingExcludesCurrentHrAndReturnsEmployeeIdentity() {
        when(actor.employeeId()).thenReturn(100L);
        Page<EmployeeResignationIntent> result = new Page<>(1, 20);
        result.setTotal(1);
        result.setRecords(List.of(intent(200L, 101L)));
        when(mapper.selectPage(any(), any())).thenReturn(result);
        when(employeeQuery.batchSummaries(any(), any(LocalDateTime.class))).thenReturn(Map.of(101L,
                new EmployeeSummary(101L, "E001", "Li Si", null, null, null, null, "REGULAR")));

        var page = service.pending(1, 20);

        assertThat(page.getRecords()).singleElement().satisfies(value -> {
            assertThat(value.employeeName()).isEqualTo("Li Si");
            assertThat(value.employeeNo()).isEqualTo("E001");
        });
    }

    @Test
    void hrCannotRejectTheirOwnIntent() {
        when(actor.employeeId()).thenReturn(100L);
        when(mapper.selectById(200L)).thenReturn(intent(200L, 100L));

        assertThatThrownBy(() -> service.reject(200L, new RejectIntentRequest("reason", 0, "request-1")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("本人");
    }

    @Test
    void hrCannotConvertTheirOwnIntent() {
        when(actor.employeeId()).thenReturn(100L);
        when(mapper.selectById(200L)).thenReturn(intent(200L, 100L));

        assertThatThrownBy(() -> service.convert(200L, new ConvertResignationIntentRequest(
                java.time.LocalDate.now(), "reason", "VOLUNTARY", null, 101L, null, null, 0, "request-2")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("本人");
    }

    @Test
    void conversionChecksPendingTasksForIntentEmployee() throws Exception {
        EmployeeResignationIntent intent = intent(200L, 101L);
        when(actor.employeeId()).thenReturn(900L);
        when(actor.userId()).thenReturn(901L);
        when(mapper.selectById(200L)).thenReturn(intent);
        when(transferService.createResignation(any(CreateResignationRequest.class)))
                .thenReturn(new TransferCreateResult(300L, "TRF", 0, "DRAFT", null, 0, false));

        service.convert(200L, new ConvertResignationIntentRequest(java.time.LocalDate.now(), "reason", "VOLUNTARY", null, 102L, null, null, 0, "request-target"));

        verify(resignationPendingTaskGuard).assertNoPendingTasks(101L, "request-target");
    }

    @Test
    void showsFormalRejectedWhenRelatedFormalProcessWasRejected() {
        when(actor.employeeId()).thenReturn(101L);
        EmployeeResignationIntent converted = intent(200L, 101L);
        converted.setStatus(ResignationIntentStatus.CONVERTED.code());
        converted.setRelatedProcessId(300L);
        Page<EmployeeResignationIntent> result = new Page<>(1, 20);
        result.setTotal(1);
        result.setRecords(List.of(converted));
        TransferProcess process = new TransferProcess();
        process.setId(300L);
        process.setStatus(TransferStatus.REJECTED.code());
        when(mapper.selectPage(any(), any())).thenReturn(result);
        when(processMapper.selectById(300L)).thenReturn(process);
        when(employeeQuery.batchSummaries(any(), any(LocalDateTime.class))).thenReturn(Map.of());

        var page = service.my(1, 20);

        assertThat(page.getRecords()).singleElement().satisfies(value -> {
            assertThat(value.status()).isEqualTo(ResignationIntentStatus.FORMAL_REJECTED.code());
            assertThat(value.statusDesc()).isEqualTo(ResignationIntentStatus.FORMAL_REJECTED.description());
        });
    }

    private EmployeeResignationIntent intent(Long id, Long employeeId) {
        EmployeeResignationIntent value = new EmployeeResignationIntent();
        value.setId(id);
        value.setIntentNo("RIN-" + id);
        value.setEmployeeId(employeeId);
        value.setReasonType("PERSONAL_DEVELOPMENT");
        value.setStatus(0);
        value.setVersion(0);
        return value;
    }
}
