package com.flowora.hr.modules.ai;

import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.ai.service.impl.AiTodoFacadeImpl;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import com.flowora.hr.modules.attendance.vo.LeaveRequestView;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.permission.model.PermissionContext;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.process.service.ProcessQueryService;
import com.flowora.hr.modules.process.vo.PageVO;
import com.flowora.hr.modules.process.vo.ProcessTaskVO;
import com.flowora.hr.modules.salary.service.SalaryQueryService;
import com.flowora.hr.modules.notification.service.NotificationQueryService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiTodoFacadeImplTests {
    @Test
    void routesPendingApprovalTodosToTheirProcessDetail() {
        CurrentUserProvider users = mock(CurrentUserProvider.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        PermissionApplicationService permissions = mock(PermissionApplicationService.class);
        ProcessQueryService processes = mock(ProcessQueryService.class);
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 20L, "E20", Set.of("process:task:list")));
        when(permissions.getPermissionContext(10L)).thenReturn(new PermissionContext(
                10L, 20L, List.of("EMPLOYEE"), Set.of("process:instance:view"), "SELF", 1, List.of()));
        ProcessTaskVO task = new ProcessTaskVO("task-8", "2078487206035177473", "approve", "审批", "请假审批",
                "LEAVE", "申请人", LocalDateTime.now(), LocalDateTime.now().plusDays(1), "PENDING", 1, List.of("APPROVE"), null);
        when(processes.myPending(anyLong(), anyLong(), any(), any(), any()))
                .thenReturn(new PageVO<>(1, 1, 20, List.of(task)));
        AiTodoFacadeImpl facade = new AiTodoFacadeImpl(users, identities, permissions, processes,
                mock(AttendanceQueryService.class), mock(SalaryQueryService.class), mock(NotificationQueryService.class));

        Map<String, Object> result = facade.currentUserTodos();
        Map<String, Object> approval = ((List<Map<String, Object>>) result.get("approvals")).getFirst();
        Map<String, Object> todo = ((List<Map<String, Object>>) result.get("items")).getFirst();

        assertThat(approval.get("instanceId")).isEqualTo("2078487206035177473");
        assertThat(todo.get("route")).isEqualTo("/approvals?tab=pending&instanceId=2078487206035177473");
    }

    @Test
    void aggregatesOnlyCurrentEmployeeDataAndDegradesIndividualSources() {
        CurrentUserProvider users = mock(CurrentUserProvider.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        PermissionApplicationService permissions = mock(PermissionApplicationService.class);
        ProcessQueryService processes = mock(ProcessQueryService.class);
        AttendanceQueryService attendance = mock(AttendanceQueryService.class);
        SalaryQueryService salary = mock(SalaryQueryService.class);
        NotificationQueryService notifications = mock(NotificationQueryService.class);
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 20L, "E20", Set.of("process:task:list", "profile:attendance:view", "salary:payslip:view")));
        when(permissions.getPermissionContext(10L)).thenReturn(new PermissionContext(
                10L, 20L, List.of("EMPLOYEE"), Set.of("process:instance:view"), "SELF", 1, List.of()));
        when(processes.myPending(anyLong(), anyLong(), any(), any(), any()))
                .thenReturn(new PageVO<>(0, 1, 20, List.of()));
        when(attendance.myLeaves(20L, java.time.YearMonth.now().toString(), "APPROVING", 1, 20))
                .thenReturn(new PageResult<>(0, 1, 20, List.of()));
        when(attendance.myBalances(20L, java.time.Year.now().getValue())).thenReturn(List.of());
        when(salary.myPayslips(20L)).thenThrow(new IllegalStateException("salary unavailable"));
        AiTodoFacadeImpl facade = new AiTodoFacadeImpl(
                users, identities, permissions, processes, attendance, salary, notifications);

        var result = facade.currentUserTodos();

        assertThat(result.get("warnings")).isEqualTo(List.of("PAYSLIP_TODOS_UNAVAILABLE"));
        assertThat(result.get("payslips")).isEqualTo(List.of());
        assertThat(result.get("evidence")).isEqualTo(List.of(
                "process.myPending", "attendance.myLeaves/myBalances", "salary.myPayslips", "notification.myUnread"));
    }

    @Test
    void includesAttendanceTodosForPersonalReportPermission() {
        CurrentUserProvider users = mock(CurrentUserProvider.class);
        AttendanceQueryService attendance = mock(AttendanceQueryService.class);
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 20L, "E20", Set.of("report:personal:view")));
        when(attendance.myLeaves(20L, java.time.YearMonth.now().toString(), "APPROVING", 1, 20))
                .thenReturn(new PageResult<>(0, 1, 20, List.of()));
        when(attendance.myBalances(20L, java.time.Year.now().getValue())).thenReturn(List.of());
        AiTodoFacadeImpl facade = new AiTodoFacadeImpl(users, mock(UserIdentityQueryService.class),
                mock(PermissionApplicationService.class), mock(ProcessQueryService.class), attendance,
                mock(SalaryQueryService.class), mock(NotificationQueryService.class));

        var result = facade.currentUserTodos();

        assertThat(result.get("warnings")).isEqualTo(List.of());
        org.mockito.Mockito.verify(attendance).myBalances(20L, java.time.Year.now().getValue());
    }

    @Test
    void doesNotTreatAnApplicantsLeaveRequestAsTheirTodo() {
        CurrentUserProvider users = mock(CurrentUserProvider.class);
        AttendanceQueryService attendance = mock(AttendanceQueryService.class);
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 20L, "E20",
                Set.of("profile:attendance:view", "process:instance:view")));
        LeaveRequestView leave = new LeaveRequestView(88L, "LV-202607-001", "ANNUAL",
                LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2),
                BigDecimal.valueOf(8), "家庭事务", "APPROVING", 99L, LocalDateTime.now());
        when(attendance.myLeaves(20L, java.time.YearMonth.now().toString(), "APPROVING", 1, 20))
                .thenReturn(new PageResult<>(1, 1, 20, List.of(leave)));
        when(attendance.myBalances(20L, java.time.Year.now().getValue())).thenReturn(List.of());
        AiTodoFacadeImpl facade = new AiTodoFacadeImpl(users, mock(UserIdentityQueryService.class),
                mock(PermissionApplicationService.class), mock(ProcessQueryService.class), attendance,
                mock(SalaryQueryService.class), mock(NotificationQueryService.class));

        var result = facade.currentUserTodos();

        assertThat(result.get("items")).isEqualTo(List.of());
    }
}
