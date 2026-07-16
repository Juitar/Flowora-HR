package com.flowora.hr.modules.attendance.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.attendance.dto.AttendanceGroupCommand;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.employee.vo.AttendanceEmployeeCandidateVO;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.organization.vo.AttendanceDepartmentCandidateVO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class EmployeeAttendanceGroupMemberResolver implements AttendanceGroupMemberResolver {
    private static final int PAGE_SIZE = 200;
    private static final int MAX_PAGES = 100;
    private final EmployeeQueryService employees;
    private final OrganizationQueryService organizations;

    public EmployeeAttendanceGroupMemberResolver(EmployeeQueryService employees,
                                                  OrganizationQueryService organizations) {
        this.employees = employees;
        this.organizations = organizations;
    }

    @Override
    public List<ResolvedAttendanceGroupMember> resolve(List<AttendanceGroupCommand.Scope> scopes,
                                                       Long operatorId) {
        if (scopes.stream().anyMatch(scope -> "POSITION".equals(scope.getScopeType()))) {
            throw invalid("岗位范围尚无受控候选服务，暂不支持新建或变更");
        }
        Set<Long> departmentIds = scopes.stream().filter(scope -> "DEPARTMENT".equals(scope.getScopeType()))
                .map(AttendanceGroupCommand.Scope::getScopeId)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        validateDepartments(departmentIds);
        List<AttendanceEmployeeCandidateVO> accessible = allAccessibleEmployees();
        Map<Long, AttendanceEmployeeCandidateVO> byId = new LinkedHashMap<>();
        accessible.forEach(item -> byId.put(item.employeeId(), item));
        Set<Long> employeeIds = scopes.stream().filter(scope -> "EMPLOYEE".equals(scope.getScopeType()))
                .map(AttendanceGroupCommand.Scope::getScopeId).collect(java.util.stream.Collectors.toSet());
        if (!byId.keySet().containsAll(employeeIds)) {
            throw invalid("考勤组包含不存在、离职或超出数据范围的员工");
        }
        List<ResolvedAttendanceGroupMember> result = new ArrayList<>();
        for (AttendanceGroupCommand.Scope scope : scopes) {
            if ("EMPLOYEE".equals(scope.getScopeType())) {
                result.add(member(scope.getScopeId(), scope));
            } else if ("DEPARTMENT".equals(scope.getScopeType())) {
                accessible.stream().filter(item -> scope.getScopeId().equals(item.departmentId()))
                        .forEach(item -> result.add(member(item.employeeId(), scope)));
            }
        }
        return deduplicate(result);
    }

    private ResolvedAttendanceGroupMember member(Long employeeId, AttendanceGroupCommand.Scope scope) {
        return new ResolvedAttendanceGroupMember(employeeId, scope.getEffectiveStartDate(), scope.getEffectiveEndDate());
    }

    private void validateDepartments(Set<Long> requested) {
        if (requested.isEmpty()) return;
        Set<Long> returned = new HashSet<>();
        List<Long> values = new ArrayList<>(requested);
        for (int from = 0; from < values.size(); from += PAGE_SIZE) {
            List<Long> chunk = values.subList(from, Math.min(values.size(), from + PAGE_SIZE));
            PageResult<AttendanceDepartmentCandidateVO> page =
                    organizations.attendanceDepartmentCandidates(null, chunk, 1, PAGE_SIZE);
            page.getRecords().forEach(item -> returned.add(item.departmentId()));
        }
        if (!returned.equals(requested)) throw invalid("考勤组包含不存在、停用或超出数据范围的部门");
    }

    private List<AttendanceEmployeeCandidateVO> allAccessibleEmployees() {
        List<AttendanceEmployeeCandidateVO> result = new ArrayList<>();
        for (int page = 1; page <= MAX_PAGES; page++) {
            PageResult<AttendanceEmployeeCandidateVO> current =
                    employees.attendanceCandidates(null, List.of(), page, PAGE_SIZE);
            result.addAll(current.getRecords());
            if ((long) page * PAGE_SIZE >= current.getTotal()) return result;
        }
        throw invalid("考勤候选员工数量超过解析上限");
    }

    private List<ResolvedAttendanceGroupMember> deduplicate(List<ResolvedAttendanceGroupMember> values) {
        Map<String, ResolvedAttendanceGroupMember> unique = new LinkedHashMap<>();
        values.forEach(item -> unique.put(item.employeeId() + ":" + item.effectiveStartDate() + ":"
                + item.effectiveEndDate(), item));
        return List.copyOf(unique.values());
    }

    private BusinessException invalid(String message) {
        return new BusinessException(2_07_003, message);
    }
}
