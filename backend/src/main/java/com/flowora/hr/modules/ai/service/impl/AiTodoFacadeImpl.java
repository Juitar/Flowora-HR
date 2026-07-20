package com.flowora.hr.modules.ai.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.ai.service.AiTodoFacade;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import com.flowora.hr.modules.attendance.vo.LeaveRequestView;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.permission.model.PermissionContext;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.process.service.ProcessQueryService;
import com.flowora.hr.modules.process.vo.ProcessTaskVO;
import com.flowora.hr.modules.salary.service.SalaryQueryService;
import com.flowora.hr.modules.notification.service.NotificationQueryService;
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
    private final NotificationQueryService notifications;

    public AiTodoFacadeImpl(CurrentUserProvider users, UserIdentityQueryService identities,
                            PermissionApplicationService permissions, ProcessQueryService processes,
                            AttendanceQueryService attendance, SalaryQueryService salary, NotificationQueryService notifications) {
        this.users = users;
        this.identities = identities;
        this.permissions = permissions;
        this.processes = processes;
        this.attendance = attendance;
        this.salary = salary;
        this.notifications = notifications;
    }

    @Override
    public Map<String, Object> currentUserTodos() {
        CurrentUser user = users.currentUser();
        if (user.employeeId() == null) {
            throw new BusinessException(ErrorCodes.NOT_FOUND, "当前账号未绑定员工档案");
        }
        List<String> warnings = new ArrayList<>();
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> approvals = user.hasAuthority("process:task:list") ? approvals(user, warnings) : List.of();
        Map<String, Object> attendance = user.hasAuthority("profile:attendance:view") || user.hasAuthority("att:leave:apply")
                || user.hasAuthority("report:personal:view") ? attendance(user, warnings) : Map.of("leaveRequests", List.of(), "leaveBalances", List.of());
        List<Map<String, Object>> payslips = user.hasAuthority("salary:payslip:view") ? payslips(user, warnings) : List.of();
        List<Map<String, Object>> items = new ArrayList<>();
        approvals.forEach(value -> items.add(todo("APPROVAL", String.valueOf(value.get("taskId")), String.valueOf(value.get("title")), "/approvals", value.get("dueTime"), "process")));
        ((List<?>) attendance.get("leaveRequests")).stream().filter(LeaveRequestView.class::isInstance)
                .map(LeaveRequestView.class::cast).forEach(value -> items.add(leaveTodo(user, value)));
        payslips.stream().filter(value -> value.get("firstReadTime") == null).forEach(value -> items.add(todo("PAYSLIP", String.valueOf(value.get("payslipId")), value.get("salaryMonth") + " 工资条待查看", "/profile/payslips", null, "salary")));
        if (user.hasAuthority("notify:message:view")) {
            long unread = notifications.unreadCount(user.userId());
            if (unread > 0) items.add(todo("NOTIFICATION", "unread", "有 " + unread + " 条未读通知", "/dashboard", null, "notification"));
        }
        result.put("items", items);
        result.put("total", items.size());
        result.put("partial", !warnings.isEmpty());
        result.put("approvals", approvals);
        result.put("attendance", attendance);
        result.put("payslips", payslips);
        result.put("warnings", warnings);
        result.put("evidence", List.of("process.myPending", "attendance.myLeaves/myBalances", "salary.myPayslips", "notification.myUnread"));
        result.put("generatedAt", OffsetDateTime.now().toString());
        return result;
    }

    private Map<String, Object> todo(String type, String id, String title, String route, Object dueTime, String sourceModule) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("type", type); value.put("id", id); value.put("title", title); value.put("route", route);
        value.put("dueTime", dueTime); value.put("sourceModule", sourceModule);
        return value;
    }

    private Map<String, Object> leaveTodo(CurrentUser user, LeaveRequestView leave) {
        String route = user.hasAuthority("process:instance:view") && leave.processInstanceId() != null
                ? "/approvals?tab=mine&instanceId=" + leave.processInstanceId()
                : "/profile/attendance";
        return todo("LEAVE", String.valueOf(leave.id()), "请假申请", route, null, "attendance");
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
                    user.employeeId(), month.toString(), "APPROVING", 1, 20).getRecords());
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
