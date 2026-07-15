package com.flowora.hr.modules.ai.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.ai.service.AiTodoFacade;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.permission.model.PermissionContext;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.process.service.ProcessQueryService;
import com.flowora.hr.modules.process.vo.ProcessTaskVO;
import com.flowora.hr.modules.salary.service.SalaryQueryService;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiTodoFacadeImpl implements AiTodoFacade {
    private final CurrentUserProvider users;
    private final UserIdentityQueryService identities;
    private final PermissionApplicationService permissions;
    private final ProcessQueryService processes;
    private final AttendanceQueryService attendance;
    private final SalaryQueryService salary;

    public AiTodoFacadeImpl(CurrentUserProvider users, UserIdentityQueryService identities,
                            PermissionApplicationService permissions, ProcessQueryService processes,
                            AttendanceQueryService attendance, SalaryQueryService salary) {
        this.users = users;
        this.identities = identities;
        this.permissions = permissions;
        this.processes = processes;
        this.attendance = attendance;
        this.salary = salary;
    }

    @Override
    public Map<String, Object> currentUserTodos() {
        CurrentUser user = users.currentUser();
        if (user.employeeId() == null) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "当前账号未绑定员工档案");
        }
        List<String> warnings = new ArrayList<>();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("approvals", approvals(user, warnings));
        result.put("attendance", attendance(user, warnings));
        result.put("payslips", payslips(user, warnings));
        result.put("warnings", warnings);
        result.put("evidence", List.of("process.myPending", "attendance.myLeaves/myBalances", "salary.myPayslips"));
        result.put("generatedAt", OffsetDateTime.now().toString());
        return result;
    }

    private List<Map<String, Object>> approvals(CurrentUser user, List<String> warnings) {
        try {
            PermissionContext context = permissions.getPermissionContext(user.userId());
            String displayName = identities.findActiveByUserId(user.userId())
                    .map(UserIdentityQueryService.UserIdentity::displayName).orElse(user.username());
            AuthPrincipal principal = new AuthPrincipal(user.userId(), user.employeeId(), user.username(),
                    displayName, 0, context.roleCodes(), context.permissionCodes());
            return processes.myPending(1, 20, null, null, principal).records().stream()
                    .map(this::approval).toList();
        } catch (RuntimeException exception) {
            warnings.add("APPROVAL_TODOS_UNAVAILABLE");
            return List.of();
        }
    }

    private Map<String, Object> attendance(CurrentUser user, List<String> warnings) {
        try {
            YearMonth month = YearMonth.now();
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("leaveRequests", attendance.myLeaves(
                    user.employeeId(), month.toString(), null, 1, 20).getRecords());
            result.put("leaveBalances", attendance.myBalances(user.employeeId(), month.getYear()));
            return result;
        } catch (RuntimeException exception) {
            warnings.add("ATTENDANCE_TODOS_UNAVAILABLE");
            return Map.of("leaveRequests", List.of(), "leaveBalances", List.of());
        }
    }

    private List<Map<String, Object>> payslips(CurrentUser user, List<String> warnings) {
        try {
            return salary.myPayslips(user.employeeId()).stream().limit(12).map(item -> {
                Map<String, Object> value = new LinkedHashMap<>();
                value.put("payslipId", item.id());
                value.put("salaryMonth", item.salaryMonth());
                value.put("publishStatus", item.publishStatus());
                value.put("firstReadTime", item.firstReadTime());
                return value;
            }).toList();
        } catch (RuntimeException exception) {
            warnings.add("PAYSLIP_TODOS_UNAVAILABLE");
            return List.of();
        }
    }

    private Map<String, Object> approval(ProcessTaskVO task) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("taskId", task.taskId());
        value.put("title", task.title());
        value.put("processType", task.processType());
        value.put("status", task.status());
        value.put("dueTime", task.dueTime());
        value.put("allowedActions", task.allowedActions());
        return value;
    }
}
