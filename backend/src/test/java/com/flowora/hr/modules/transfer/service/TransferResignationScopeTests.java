package com.flowora.hr.modules.transfer.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.crypto.EmployeeCryptoService;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.vo.AttendanceEmployeeCandidateVO;
import com.flowora.hr.modules.employee.vo.EmployeeLifecycleSnapshot;
import com.flowora.hr.modules.organization.service.OrganizationApprovalQueryService;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.transfer.dto.CreateResignationRequest;
import com.flowora.hr.modules.transfer.integration.*;
import com.flowora.hr.modules.transfer.mapper.*;
import com.flowora.hr.modules.transfer.service.impl.TransferApplicationServiceImpl;
import com.flowora.hr.modules.transfer.service.impl.TransferExportWorker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferResignationScopeTests {
    @Mock private ResignationHierarchyGuard resignationHierarchyGuard;
    @Mock private ResignationHandoverGuard resignationHandoverGuard;
    @Mock private CeoEmploymentGuard ceoEmploymentGuard;
    @Mock private ResignationPendingTaskGuard resignationPendingTaskGuard;
    @Mock private TransferProcessMapper processMapper;
    @Mock private TransferOnboardingMapper onboardingMapper;
    @Mock private TransferRegularizationMapper regularizationMapper;
    @Mock private TransferJobChangeMapper jobMapper;
    @Mock private TransferResignationMapper resignationMapper;
    @Mock private TransferOperationRecordMapper operationMapper;
    @Mock private TransferExportTaskMapper exportMapper;
    @Mock private TransferNumberService numberService;
    @Mock private TransferExportWriter exportWriter;
    @Mock private EmployeeQueryService employeeQueryService;
    @Mock private OrganizationQueryService organizationQueryService;
    @Mock private OrganizationApprovalQueryService organizationApprovalQueryService;
    @Mock private EmployeeCryptoService crypto;
    @Mock private TransferActorProvider actor;
    @Mock private TransferDataScopeGateway dataScope;
    @Mock private ApprovalGateway approval;
    @Mock private TransferAttachmentGateway attachments;
    @Mock private TransferAuditGateway audit;
    @Mock private TransferEffectService effectService;
    @Mock private TransferExportWorker exportWorker;
    @Mock private JobTransferReportResolver jobTransferReportResolver;
    @Mock private ObjectMapper objectMapper;
    @InjectMocks private TransferApplicationServiceImpl service;

    @Test
    void hidesCandidatesOutsideTheResignationDataScope() {
        when(employeeQueryService.activeEmployeeCandidates(null, 50)).thenReturn(List.of(
                new AttendanceEmployeeCandidateVO(1L, "E001", "可见员工", 10L, "研发部", 1),
                new AttendanceEmployeeCandidateVO(2L, "E002", "不可见员工", 20L, "财务部", 2)));
        when(dataScope.allowed("emp-flow:resignation:create", 1L, Set.of(10L))).thenReturn(true);
        when(dataScope.allowed("emp-flow:resignation:create", 2L, Set.of(20L))).thenReturn(false);

        assertThat(service.resignationCandidates(false, null))
                .extracting(candidate -> candidate.employeeId())
                .containsExactly(1L);
    }

    @Test
    void rejectsDirectSubmissionOutsideTheResignationDataScope() {
        when(employeeQueryService.lifecycleSnapshot(2L)).thenReturn(snapshot(2L, 20L));
        when(dataScope.allowed("emp-flow:resignation:create", 2L, Set.of(20L))).thenReturn(false);
        CreateResignationRequest request = new CreateResignationRequest(2L, LocalDate.now(), "PERSONAL",
                "VOLUNTARY", null, 3L, null, List.of(), "resignation-scope-test");

        assertThatThrownBy(() -> service.createResignation(request)).isInstanceOf(BusinessException.class);

        verify(dataScope).allowed("emp-flow:resignation:create", 2L, Set.of(20L));
        verify(resignationHierarchyGuard).assertAllowed(2L, "VOLUNTARY");
        verify(processMapper, never()).insert(org.mockito.ArgumentMatchers
                .<com.flowora.hr.modules.transfer.entity.TransferProcess>any());
    }

    @Test
    void createsRegularizationFailureResignationWithoutARequestScopedActor() throws Exception {
        when(employeeQueryService.lifecycleSnapshot(2L)).thenReturn(snapshot(2L, 20L));
        when(processMapper.selectCount(any())).thenReturn(0L);
        when(numberService.nextTransferNo()).thenReturn("TR-RESIGN-001");
        when(processMapper.insert(org.mockito.ArgumentMatchers
                .<com.flowora.hr.modules.transfer.entity.TransferProcess>any())).thenAnswer(invocation -> {
            invocation.getArgument(0, com.flowora.hr.modules.transfer.entity.TransferProcess.class).setId(88L);
            return 1;
        });
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");

        service.createResignationFromRegularization(77L, 2L, LocalDate.now(), 3L, null,
                "regularization-failure-resignation");

        verifyNoInteractions(dataScope);
        verify(processMapper).insert(org.mockito.ArgumentMatchers
                .<com.flowora.hr.modules.transfer.entity.TransferProcess>any());
    }

    @Test
    void rejectsJobTransferReportCandidateOutsideTheDataScope() {
        when(dataScope.allowed("emp-flow:job-transfer:create", 2L, Set.of(20L))).thenReturn(false);

        assertThatThrownBy(() -> service.jobTransferReportCandidate(20L, 2L))
                .isInstanceOf(BusinessException.class);

        verifyNoInteractions(jobTransferReportResolver);
    }

    private EmployeeLifecycleSnapshot snapshot(Long employeeId, Long departmentId) {
        return new EmployeeLifecycleSnapshot(employeeId, "E" + employeeId, 1, 1, departmentId, 1L,
                "P1", null, null, 1, 1, LocalDate.now(), BigDecimal.TEN, null, null);
    }
}
