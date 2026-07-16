package com.flowora.hr.modules.employee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.employee.entity.Employee;
import com.flowora.hr.modules.employee.entity.EmployeeChangeLog;
import com.flowora.hr.modules.employee.entity.EmployeeWorkHistory;
import com.flowora.hr.modules.employee.entity.EmployeeWorkInfo;
import com.flowora.hr.modules.employee.enums.EmployeeStatus;
import com.flowora.hr.modules.employee.mapper.EmployeeChangeLogMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeWorkHistoryMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeWorkInfoMapper;
import com.flowora.hr.modules.employee.service.EmployeeScopeProjectionService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class EmployeeScopeProjectionServiceImpl implements EmployeeScopeProjectionService {
    private final EmployeeMapper employeeMapper;
    private final EmployeeWorkInfoMapper workMapper;
    private final EmployeeWorkHistoryMapper workHistoryMapper;
    private final EmployeeChangeLogMapper changeMapper;

    public EmployeeScopeProjectionServiceImpl(EmployeeMapper employeeMapper,
                                              EmployeeWorkInfoMapper workMapper,
                                              EmployeeWorkHistoryMapper workHistoryMapper,
                                              EmployeeChangeLogMapper changeMapper) {
        this.employeeMapper = employeeMapper;
        this.workMapper = workMapper;
        this.workHistoryMapper = workHistoryMapper;
        this.changeMapper = changeMapper;
    }

    @Override
    public Optional<EmployeeScopeProjection> find(Long employeeId, LocalDateTime effectiveTime) {
        if (employeeId == null) return Optional.empty();
        Employee employee = employeeMapper.selectById(employeeId);
        if (employee == null) return Optional.empty();
        EmployeeWorkInfo work = workMapper.selectOne(new LambdaQueryWrapper<EmployeeWorkInfo>()
                .eq(EmployeeWorkInfo::getEmployeeId, employeeId));
        if (work == null) return Optional.empty();
        LocalDateTime at = effectiveTime == null ? LocalDateTime.now() : effectiveTime;
        Long departmentId = departmentAt(employeeId, work, at.toLocalDate());
        return Optional.of(new EmployeeScopeProjection(employeeId, departmentId, statusAt(employee, at)));
    }

    @Override
    public List<Long> findActiveEmployeeIds(Set<Long> departmentIds) {
        LambdaQueryWrapper<EmployeeWorkInfo> workQuery = new LambdaQueryWrapper<EmployeeWorkInfo>()
                .select(EmployeeWorkInfo::getEmployeeId)
                .le(EmployeeWorkInfo::getEffectiveStartDate, LocalDate.now())
                .and(wrapper -> wrapper.isNull(EmployeeWorkInfo::getEffectiveEndDate)
                        .or().ge(EmployeeWorkInfo::getEffectiveEndDate, LocalDate.now()));
        if (departmentIds != null && !departmentIds.isEmpty()) {
            workQuery.in(EmployeeWorkInfo::getDepartmentId, departmentIds);
        }
        List<Long> employeeIds = workMapper.selectList(workQuery).stream()
                .map(EmployeeWorkInfo::getEmployeeId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (employeeIds.isEmpty()) return List.of();
        return employeeMapper.selectList(new LambdaQueryWrapper<Employee>()
                        .select(Employee::getId)
                        .in(Employee::getId, employeeIds)
                        .in(Employee::getStatus, EmployeeStatus.PROBATION.code(),
                                EmployeeStatus.REGULAR.code(), EmployeeStatus.PENDING_LEAVE.code())
                        .orderByAsc(Employee::getId))
                .stream().map(Employee::getId).toList();
    }

    @Override
    public List<Long> findEmployeeIds() {
        return employeeMapper.selectList(new LambdaQueryWrapper<Employee>()
                        .select(Employee::getId)
                        .orderByAsc(Employee::getId))
                .stream().map(Employee::getId).toList();
    }

    private Long departmentAt(Long employeeId, EmployeeWorkInfo current, LocalDate at) {
        List<EmployeeWorkHistory> future = workHistoryMapper.selectList(
                new LambdaQueryWrapper<EmployeeWorkHistory>()
                        .eq(EmployeeWorkHistory::getEmployeeId, employeeId)
                        .gt(EmployeeWorkHistory::getEffectiveDate, at)
                        .orderByAsc(EmployeeWorkHistory::getEffectiveDate, EmployeeWorkHistory::getCreateTime));
        return future.isEmpty() ? current.getDepartmentId() : future.getFirst().getOldDeptId();
    }

    private String statusAt(Employee employee, LocalDateTime at) {
        EmployeeChangeLog next = changeMapper.selectOne(new LambdaQueryWrapper<EmployeeChangeLog>()
                .eq(EmployeeChangeLog::getEmployeeId, employee.getId())
                .eq(EmployeeChangeLog::getFieldName, "status")
                .gt(EmployeeChangeLog::getCreateTime, at)
                .orderByAsc(EmployeeChangeLog::getCreateTime)
                .last("LIMIT 1"));
        int status = next == null ? employee.getStatus() : Integer.parseInt(next.getOldValue());
        return EmployeeStatus.of(status).name();
    }
}
