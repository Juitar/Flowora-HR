package com.flowora.hr.modules.employee.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.employee.constant.EmployeeErrorCode;
import com.flowora.hr.modules.employee.crypto.EmployeeCryptoService;
import com.flowora.hr.modules.employee.dto.EmployeeLifecycleChangeCommand;
import com.flowora.hr.modules.employee.dto.EmployeeAccountSyncCommand;
import com.flowora.hr.modules.employee.entity.Employee;
import com.flowora.hr.modules.employee.entity.EmployeeCommandRecord;
import com.flowora.hr.modules.employee.entity.EmployeeNoReusePool;
import com.flowora.hr.modules.employee.entity.EmployeePersonalInfo;
import com.flowora.hr.modules.employee.entity.EmployeeSalaryInfo;
import com.flowora.hr.modules.employee.entity.EmployeeWorkHistory;
import com.flowora.hr.modules.employee.entity.EmployeeWorkInfo;
import com.flowora.hr.modules.employee.enums.LifecycleChangeType;
import com.flowora.hr.modules.employee.integration.EmployeeAccessGateway;
import com.flowora.hr.modules.employee.integration.EmployeeAccessContext;
import com.flowora.hr.modules.employee.integration.EmployeeExternalGateway;
import com.flowora.hr.modules.employee.mapper.*;
import com.flowora.hr.modules.employee.service.impl.EmployeeApplicationServiceImpl;
import com.flowora.hr.modules.organization.service.OrganizationEmployeeRelationApplicationService;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.organization.vo.EmployeeRelationChangeResult;
import com.flowora.hr.modules.organization.vo.OrganizationValidationVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeApplicationServiceImplTest {
    @Mock private EmployeeMapper employeeMapper;
    @Mock private EmployeePersonalInfoMapper personalMapper;
    @Mock private EmployeeWorkInfoMapper workMapper;
    @Mock private EmployeeSalaryInfoMapper salaryMapper;
    @Mock private EmployeeSalaryHistoryMapper salaryHistoryMapper;
    @Mock private EmployeeNoReusePoolMapper reusePoolMapper;
    @Mock private EmployeeChangeLogMapper changeMapper;
    @Mock private EmployeeCommandRecordMapper commandMapper;
    @Mock private EmployeeWorkHistoryMapper workHistoryMapper;
    @Mock private EmployeeNumberService numberService;
    @Mock private EmployeeCryptoService crypto;
    @Mock private EmployeeAccessGateway accessGateway;
    @Mock private EmployeeExternalGateway externalGateway;
    @Mock private OrganizationQueryService organizationQueryService;
    @Mock private OrganizationEmployeeRelationApplicationService relationService;
    @Mock private CurrentUserProvider currentUsers;
    @Mock private EmployeeDirectoryService employeeDirectoryService;

    private EmployeeApplicationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new EmployeeApplicationServiceImpl(employeeMapper, personalMapper, workMapper, salaryMapper,
                salaryHistoryMapper, reusePoolMapper, changeMapper, commandMapper, workHistoryMapper, numberService,
                crypto, accessGateway, externalGateway, organizationQueryService, currentUsers, employeeDirectoryService,
                relationService, new ObjectMapper());
    }

    @Test
    void abortsWhenEmployeeOptimisticLockUpdateAffectsNoRows() {
        prepare(LifecycleChangeType.REGULARIZATION);
        when(employeeMapper.updateById(any(Employee.class))).thenReturn(0);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.applyLifecycleChange(command(LifecycleChangeType.REGULARIZATION, null, null)));

        assertEquals(204030, exception.getCode());
        verifyNoInteractions(changeMapper, workHistoryMapper, salaryHistoryMapper);
        verify(commandMapper, never()).insert(any(EmployeeCommandRecord.class));
    }

    @Test
    void abortsWhenWorkInfoOptimisticLockUpdateAffectsNoRows() {
        prepare(LifecycleChangeType.TRANSFER);
        when(organizationQueryService.validate(any())).thenReturn(
                new OrganizationValidationVO(true, java.util.List.of(), java.util.List.of(), "org-1"));
        when(employeeMapper.updateById(any(Employee.class))).thenReturn(1);
        when(workMapper.updateById(any(EmployeeWorkInfo.class))).thenReturn(0);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.applyLifecycleChange(command(LifecycleChangeType.TRANSFER, null, null)));

        assertEquals(204030, exception.getCode());
        verify(workHistoryMapper).insert(any(EmployeeWorkHistory.class));
        verifyNoInteractions(changeMapper, salaryHistoryMapper);
        verify(commandMapper, never()).insert(any(EmployeeCommandRecord.class));
    }

    @Test
    void abortsWhenSalaryOptimisticLockUpdateAffectsNoRows() {
        prepare(LifecycleChangeType.REGULARIZATION);
        when(employeeMapper.updateById(any(Employee.class))).thenReturn(1);
        EmployeeSalaryInfo salary = new EmployeeSalaryInfo();
        salary.setEmployeeId(1001L);
        salary.setBaseSalary(BigDecimal.valueOf(10000));
        when(salaryMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(salary);
        when(salaryMapper.updateById(any(EmployeeSalaryInfo.class))).thenReturn(0);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.applyLifecycleChange(command(LifecycleChangeType.REGULARIZATION, null, BigDecimal.valueOf(11000))));

        assertEquals(204030, exception.getCode());
        verifyNoInteractions(changeMapper, salaryHistoryMapper);
        verify(commandMapper, never()).insert(any(EmployeeCommandRecord.class));
    }

    @Test
    void recyclesSameYearEmployeeNumberUsingItsEmbeddedDepartmentCode() {
        prepare(LifecycleChangeType.LEAVE);
        Employee employee = employeeMapper.selectById(1001L);
        employee.setEmployeeNo("202603007");
        when(employeeMapper.updateById(any(Employee.class))).thenReturn(1);

        service.applyLifecycleChange(command(LifecycleChangeType.LEAVE, null, null));

        verify(reusePoolMapper).insert(argThat((EmployeeNoReusePool pool) -> "202603007".equals(pool.getEmployeeNo())
                && pool.getYear() == 2026 && "03".equals(pool.getDeptCode())
                && Long.valueOf(1001L).equals(pool.getSourceEmployeeId())));
        verifyNoInteractions(organizationQueryService);
    }

    @Test
    void doesNotRecycleCrossYearOrInvalidEmployeeNumber() {
        prepare(LifecycleChangeType.LEAVE);
        Employee employee = employeeMapper.selectById(1001L);
        employee.setEmployeeNo("202503007");
        when(employeeMapper.updateById(any(Employee.class))).thenReturn(1);

        service.applyLifecycleChange(command(LifecycleChangeType.LEAVE, null, null));

        verify(reusePoolMapper, never()).insert(any(EmployeeNoReusePool.class));

        reset(reusePoolMapper, employeeMapper, commandMapper, relationService, changeMapper, workMapper);
        prepare(LifecycleChangeType.LEAVE);
        employeeMapper.selectById(1001L).setEmployeeNo("E20250001");
        when(employeeMapper.updateById(any(Employee.class))).thenReturn(1);

        service.applyLifecycleChange(command(LifecycleChangeType.LEAVE, null, null));

        verify(reusePoolMapper, never()).insert(any(EmployeeNoReusePool.class));
    }

    @Test
    void rejectsSelfUpdateForAnotherEmployeeBeforeDataAccess() {
        when(currentUsers.currentUser()).thenReturn(new CurrentUser(9001L, 1001L, "E001", Set.of()));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.updateSelf(2002L,
                        new com.flowora.hr.modules.employee.dto.UpdateEmployeeRequest(
                                1, Map.of("email", "x@y.com"))));

        assertEquals(EmployeeErrorCode.ACCESS_FORBIDDEN, exception.getCode());
        verifyNoInteractions(accessGateway, employeeMapper, personalMapper);
    }

    @Test
    void synchronizesAccountAndRecordsIdempotencyResult() {
        Employee employee = new Employee();
        employee.setId(1001L);
        employee.setVersion(2);
        when(employeeMapper.selectById(1001L)).thenReturn(employee);
        when(employeeMapper.updateById(employee)).thenReturn(1);

        service.syncAccount(new EmployeeAccountSyncCommand(
                1001L, 9001L, "PASSWORD_EXPIRED", "account-sync-1"));

        assertEquals(9001L, employee.getUserId());
        assertEquals("PASSWORD_EXPIRED", employee.getAccountStatus());
        verify(commandMapper).insert(argThat((EmployeeCommandRecord record) -> "ACCOUNT_SYNC".equals(record.getCommandType())
                && Long.valueOf(1001L).equals(record.getEmployeeId())
                && "account-sync-1".equals(record.getRequestId())));
    }

    @Test
    void rejectsAccountSyncReplayWithDifferentPayload() {
        Employee employee = new Employee();
        employee.setId(1001L);
        employee.setUserId(9001L);
        employee.setAccountStatus("PASSWORD_EXPIRED");
        EmployeeCommandRecord previous = new EmployeeCommandRecord();
        previous.setRequestId("account-sync-1");
        previous.setCommandType("ACCOUNT_SYNC");
        previous.setEmployeeId(1001L);
        when(commandMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(previous);
        when(employeeMapper.selectById(1001L)).thenReturn(employee);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.syncAccount(new EmployeeAccountSyncCommand(
                        1001L, 9002L, "PASSWORD_EXPIRED", "account-sync-1")));

        assertEquals(EmployeeErrorCode.VERSION_CONFLICT, exception.getCode());
        verify(employeeMapper, never()).updateById(any(Employee.class));
    }

    @Test
    void rejectsEditableUpdateWhenPersonalRowWasNotUpdated() {
        when(currentUsers.currentUser()).thenReturn(new CurrentUser(9001L, 1001L, "E001", Set.of()));
        Employee employee = new Employee();
        employee.setId(1001L);
        employee.setVersion(3);
        EmployeePersonalInfo personal = new EmployeePersonalInfo();
        personal.setEmployeeId(1001L);
        personal.setEmail("old@example.com");
        when(employeeMapper.selectById(1001L)).thenReturn(employee);
        when(personalMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(personal);
        when(personalMapper.updateById(personal)).thenReturn(0);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.updateSelf(1001L,
                        new com.flowora.hr.modules.employee.dto.UpdateEmployeeRequest(
                                3, Map.of("email", "new@example.com"))));

        assertEquals(EmployeeErrorCode.VERSION_CONFLICT, exception.getCode());
        verify(employeeMapper, never()).updateById(any(Employee.class));
    }

    @Test
    void updatesSelfEditableFieldThroughSelfFieldPolicy() {
        when(currentUsers.currentUser()).thenReturn(new CurrentUser(9001L, 1001L, "E001", Set.of()));
        Employee employee = new Employee();
        employee.setId(1001L);
        employee.setVersion(3);
        EmployeePersonalInfo personal = new EmployeePersonalInfo();
        personal.setEmployeeId(1001L);
        personal.setEmail("old@example.com");
        when(employeeMapper.selectById(1001L)).thenReturn(employee);
        when(personalMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(personal);
        when(personalMapper.updateById(personal)).thenReturn(1);
        when(employeeMapper.updateById(employee)).thenReturn(1);

        var result = service.updateSelf(1001L,
                new com.flowora.hr.modules.employee.dto.UpdateEmployeeRequest(
                        3, Map.of("email", "new@example.com")));

        assertEquals(Set.of("email"), result.updatedFields());
        assertEquals("new@example.com", personal.getEmail());
        verifyNoInteractions(accessGateway);
    }

    @Test
    void rejectsSelfUpdateForAFieldOutsideTheProfileWhitelist() {
        when(currentUsers.currentUser()).thenReturn(new CurrentUser(9001L, 1001L, "E001", Set.of("profile:me:view")));
        Employee employee = new Employee(); employee.setId(1001L); employee.setVersion(3);
        EmployeePersonalInfo personal = new EmployeePersonalInfo(); personal.setEmployeeId(1001L);
        when(employeeMapper.selectById(1001L)).thenReturn(employee);
        when(personalMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(personal);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.updateSelf(1001L,
                new com.flowora.hr.modules.employee.dto.UpdateEmployeeRequest(3, Map.of("departmentId", 2L))));

        assertEquals(EmployeeErrorCode.FIELD_FORBIDDEN, exception.getCode());
        verifyNoInteractions(accessGateway);
        verify(personalMapper, never()).updateById(any(EmployeePersonalInfo.class));
    }

    @Test
    void rejectsSelfUpdateWithAStaleVersionBeforeChangingPersonalInfo() {
        when(currentUsers.currentUser()).thenReturn(new CurrentUser(9001L, 1001L, "E001", Set.of("profile:me:view")));
        Employee employee = new Employee(); employee.setId(1001L); employee.setVersion(3);
        when(employeeMapper.selectById(1001L)).thenReturn(employee);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.updateSelf(1001L,
                new com.flowora.hr.modules.employee.dto.UpdateEmployeeRequest(2, Map.of("email", "new@example.com"))));

        assertEquals(EmployeeErrorCode.VERSION_CONFLICT, exception.getCode());
        verifyNoInteractions(personalMapper, accessGateway);
    }

    private void prepare(LifecycleChangeType type) {
        Employee employee = new Employee();
        employee.setId(1001L);
        employee.setStatus(1);
        employee.setEmployeeNo("E001");
        EmployeeWorkInfo work = new EmployeeWorkInfo();
        work.setEmployeeId(1001L);
        work.setDepartmentId(10L);
        work.setPositionId(20L);
        work.setVersion(0);
        when(employeeMapper.selectById(1001L)).thenReturn(employee);
        when(workMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(work);
        when(relationService.applyChange(any())).thenReturn(new EmployeeRelationChangeResult(1, "org-1", Set.of(10L)));
    }

    private EmployeeLifecycleChangeCommand command(LifecycleChangeType type, BigDecimal adjustment, BigDecimal newBaseSalary) {
        return new EmployeeLifecycleChangeCommand(1001L, type, 11L, 21L, "P6", null,
                LocalDateTime.of(2026, 7, 15, 10, 0), "process-1", 1, adjustment, newBaseSalary, "request-1");
    }
}
