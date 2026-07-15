package com.flowora.hr.modules.employee.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.crypto.EmployeeCryptoService;
import com.flowora.hr.modules.employee.dto.EmployeeLifecycleChangeCommand;
import com.flowora.hr.modules.employee.entity.Employee;
import com.flowora.hr.modules.employee.entity.EmployeeCommandRecord;
import com.flowora.hr.modules.employee.entity.EmployeeSalaryInfo;
import com.flowora.hr.modules.employee.entity.EmployeeWorkHistory;
import com.flowora.hr.modules.employee.entity.EmployeeWorkInfo;
import com.flowora.hr.modules.employee.enums.LifecycleChangeType;
import com.flowora.hr.modules.employee.integration.EmployeeAccessGateway;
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

    private EmployeeApplicationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new EmployeeApplicationServiceImpl(employeeMapper, personalMapper, workMapper, salaryMapper,
                salaryHistoryMapper, reusePoolMapper, changeMapper, commandMapper, workHistoryMapper, numberService,
                crypto, accessGateway, externalGateway, organizationQueryService, relationService, new ObjectMapper());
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

    private void prepare(LifecycleChangeType type) {
        Employee employee = new Employee();
        employee.setId(1001L);
        employee.setStatus(1);
        employee.setEmployeeNo("E001");
        EmployeeWorkInfo work = new EmployeeWorkInfo();
        work.setEmployeeId(1001L);
        work.setDepartmentId(10L);
        work.setPositionId(20L);
        when(employeeMapper.selectById(1001L)).thenReturn(employee);
        when(workMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(work);
        when(relationService.applyChange(any())).thenReturn(new EmployeeRelationChangeResult(1, "org-1", Set.of(10L)));
    }

    private EmployeeLifecycleChangeCommand command(LifecycleChangeType type, BigDecimal adjustment, BigDecimal newBaseSalary) {
        return new EmployeeLifecycleChangeCommand(1001L, type, 11L, 21L, "P6", null,
                LocalDateTime.of(2026, 7, 15, 10, 0), "process-1", 1, adjustment, newBaseSalary, "request-1");
    }
}
