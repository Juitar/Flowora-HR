package com.flowora.hr.modules.employee.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.employee.crypto.EmployeeCryptoService;
import com.flowora.hr.modules.employee.entity.Employee;
import com.flowora.hr.modules.employee.entity.EmployeeChangeLog;
import com.flowora.hr.modules.employee.entity.EmployeePersonalInfo;
import com.flowora.hr.modules.employee.entity.EmployeeWorkHistory;
import com.flowora.hr.modules.employee.entity.EmployeeWorkInfo;
import com.flowora.hr.modules.employee.mapper.EmployeeChangeLogMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeMapper;
import com.flowora.hr.modules.employee.mapper.EmployeePersonalInfoMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeSalaryInfoMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeWorkHistoryMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeWorkInfoMapper;
import com.flowora.hr.modules.employee.integration.EmployeeAccessGateway;
import com.flowora.hr.modules.employee.integration.EmployeeAccessContext;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.employee.service.impl.EmployeeQueryServiceImpl;
import com.flowora.hr.modules.organization.service.OrganizationEmployeeRelationQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
class EmployeeQueryServiceImplTest {
    @Mock private EmployeeMapper employeeMapper;
    @Mock private EmployeePersonalInfoMapper personalMapper;
    @Mock private EmployeeWorkInfoMapper workMapper;
    @Mock private EmployeeSalaryInfoMapper salaryMapper;
    @Mock private EmployeeChangeLogMapper changeMapper;
    @Mock private EmployeeWorkHistoryMapper workHistoryMapper;
    @Mock private EmployeeAccessGateway accessGateway;
    @Mock private EmployeeCryptoService crypto;
    @Mock private OrganizationEmployeeRelationQueryService relationQueryService;
    @Mock private CurrentUserProvider currentUsers;

    private EmployeeQueryServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new EmployeeQueryServiceImpl(employeeMapper, personalMapper, workMapper, salaryMapper,
                changeMapper, workHistoryMapper, accessGateway, crypto, relationQueryService, currentUsers);
    }

    @Test
    void returnsWorkAndStatusAsOfRequestedHistoricalTime() {
        Employee employee = new Employee();
        employee.setId(1001L);
        employee.setEmployeeNo("E001");
        employee.setStatus(2);
        employee.setHireDate(LocalDate.of(2024, 1, 8));
        employee.setVersion(7);
        EmployeePersonalInfo personal = new EmployeePersonalInfo();
        personal.setEmployeeId(1001L);
        personal.setName("张三");
        EmployeeWorkInfo currentWork = new EmployeeWorkInfo();
        currentWork.setEmployeeId(1001L);
        currentWork.setDepartmentId(20L);
        currentWork.setPositionId(200L);
        currentWork.setJobLevel("P6");
        EmployeeWorkHistory transfer = new EmployeeWorkHistory();
        transfer.setEmployeeId(1001L);
        transfer.setOldDeptId(10L);
        transfer.setOldPositionId(100L);
        transfer.setOldJobLevel("P5");
        transfer.setEffectiveDate(LocalDate.of(2026, 7, 15));
        EmployeeChangeLog regularization = new EmployeeChangeLog();
        regularization.setEmployeeId(1001L);
        regularization.setFieldName("status");
        regularization.setOldValue("1");
        regularization.setNewValue("2");
        regularization.setCreateTime(LocalDateTime.of(2026, 7, 15, 9, 0));

        when(employeeMapper.selectBatchIds(List.of(1001L))).thenReturn(List.of(employee));
        when(personalMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(personal);
        when(workMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(currentWork);
        when(workHistoryMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(transfer));
        when(changeMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(regularization);

        var summary = service.batchSummaries(List.of(1001L), LocalDateTime.of(2026, 7, 14, 12, 0)).get(1001L);

        assertEquals(10L, summary.departmentId());
        assertEquals(100L, summary.positionId());
        assertEquals("P5", summary.jobLevel());
        assertEquals("PROBATION", summary.employmentStatus());
        assertEquals(LocalDate.of(2024, 1, 8), summary.entryDate());
        assertEquals(7L, summary.version());
    }

    @Test
    void returnsACompleteSummaryForAResignedEmployeeAtHistoricalTime() {
        Employee employee = new Employee();
        employee.setId(1002L);
        employee.setEmployeeNo("E002");
        employee.setStatus(4);
        employee.setHireDate(LocalDate.of(2023, 3, 1));
        employee.setVersion(12);
        EmployeePersonalInfo personal = new EmployeePersonalInfo();
        personal.setEmployeeId(1002L);
        personal.setName("Li Si");
        EmployeeWorkInfo work = new EmployeeWorkInfo();
        work.setEmployeeId(1002L);
        work.setDepartmentId(20L);
        work.setPositionId(200L);
        work.setJobLevel("P6");
        EmployeeChangeLog resignation = new EmployeeChangeLog();
        resignation.setEmployeeId(1002L);
        resignation.setFieldName("status");
        resignation.setOldValue("2");
        resignation.setNewValue("4");
        resignation.setCreateTime(LocalDateTime.of(2026, 7, 15, 9, 0));

        when(employeeMapper.selectBatchIds(any())).thenReturn(List.of(employee));
        when(personalMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(personal);
        when(workMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(work);
        when(workHistoryMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());
        when(changeMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(resignation);

        var result = service.batchSummary(new com.flowora.hr.modules.employee.dto.EmployeeSummaryBatchQuery(
                List.of(1002L), Set.of("employeeNo", "name", "departmentId", "employmentStatus", "entryDate", "version"),
                LocalDateTime.of(2026, 7, 14, 12, 0)));
        var summary = result.records().getFirst();

        assertEquals("E002", summary.employeeNo());
        assertEquals("Li Si", summary.name());
        assertEquals(20L, summary.departmentId());
        assertEquals("REGULAR", summary.employmentStatus());
        assertEquals(LocalDate.of(2023, 3, 1), summary.entryDate());
        assertEquals(12L, summary.version());
    }

    @Test
    void redactsChangeLogValuesBeforeReturningThem() {
        Employee employee = new Employee();
        employee.setId(1001L);
        EmployeeChangeLog change = new EmployeeChangeLog();
        change.setId(1L);
        change.setFieldName("email");
        change.setOldValue("old@example.test");
        change.setNewValue("new@example.test");
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<EmployeeChangeLog> page =
                new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(1, 20);
        page.setTotal(1);
        page.setRecords(List.of(change));

        when(accessGateway.resolve("emp:detail:view", 1001L)).thenReturn(
                new EmployeeAccessContext(true, true, null, Set.of(), Set.of(), Set.of(), true, false, 1L));
        when(employeeMapper.selectById(1001L)).thenReturn(employee);
        when(changeMapper.selectPage(any(), any(LambdaQueryWrapper.class))).thenReturn(page);

        var result = service.changeLogs(1001L, 1, 20);

        assertEquals("[REDACTED]", result.getRecords().getFirst().oldValue());
        assertEquals("[REDACTED]", result.getRecords().getFirst().newValue());
    }

    @Test
    void hidesPersonalFieldsWithoutSensitiveFieldPermission() {
        Employee employee = new Employee();
        employee.setId(1001L);
        EmployeePersonalInfo personal = new EmployeePersonalInfo();
        personal.setEmployeeId(1001L);
        personal.setName("张三");
        personal.setEmail("person@example.test");
        personal.setBirthday(LocalDate.of(1990, 1, 1));
        personal.setRegisteredAddress("户籍地址");
        personal.setCurrentAddress("现住地址");
        personal.setEmergencyContact("紧急联系人");
        personal.setEmergencyPhone("13812345678");
        when(accessGateway.resolve("emp:detail:view", 1001L)).thenReturn(
                new EmployeeAccessContext(true, false, null, Set.of(), Set.of(), Set.of(), false, false, 1L));
        when(employeeMapper.selectById(1001L)).thenReturn(employee);
        when(personalMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(personal);
        when(workMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(salaryMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
        when(crypto.decrypt(null)).thenReturn(null);

        var result = service.detail(1001L);

        assertEquals(null, result.personalInfo().email());
        assertEquals(null, result.personalInfo().birthday());
        assertEquals(null, result.personalInfo().registeredAddress());
        assertEquals(null, result.personalInfo().currentAddress());
        assertEquals(null, result.personalInfo().emergencyContact());
        assertEquals(null, result.personalInfo().emergencyPhone());
    }

    @Test
    void readsOwnProfileWithoutDirectoryPermissionAndExcludesSensitiveData() {
        Employee employee = new Employee();
        employee.setId(1001L); employee.setEmployeeNo("E001"); employee.setVersion(3);
        EmployeePersonalInfo personal = new EmployeePersonalInfo();
        personal.setEmployeeId(1001L); personal.setEmail("employee@example.test"); personal.setIdCard("encrypted-id-card");
        EmployeeWorkInfo work = new EmployeeWorkInfo();
        work.setEmployeeId(1001L); work.setDepartmentId(10L);
        when(currentUsers.currentUser()).thenReturn(new CurrentUser(9001L, 1001L, "E001", Set.of("profile:me:view")));
        when(employeeMapper.selectById(1001L)).thenReturn(employee);
        when(personalMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(personal);
        when(workMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(work);

        var result = service.detailSelf(1001L);

        assertEquals("employee@example.test", result.personalInfo().email());
        assertEquals(null, result.personalInfo().idCard());
        assertEquals(null, result.salaryInfo());
        verifyNoInteractions(accessGateway, salaryMapper, crypto);
    }

    @Test
    void rejectsSelfProfileRequestForAnotherEmployeeBeforeDataAccess() {
        when(currentUsers.currentUser()).thenReturn(new CurrentUser(9001L, 1001L, "E001", Set.of("profile:me:view")));

        BusinessException exception = assertThrows(BusinessException.class, () -> service.detailSelf(2002L));

        assertEquals(204021, exception.getCode());
        verifyNoInteractions(employeeMapper, personalMapper, workMapper, accessGateway);
    }

    @Test
    void directoryDetailStillRequiresDirectoryPermission() {
        when(accessGateway.resolve("emp:detail:view", 1001L)).thenReturn(
                new EmployeeAccessContext(false, false, null, Set.of(), Set.of(), Set.of(), false, false, 9001L));

        assertThrows(BusinessException.class, () -> service.detail(1001L));
        verifyNoInteractions(employeeMapper, personalMapper, workMapper);
    }
}
