package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.ai.service.AiTodoFacade;
import com.flowora.hr.modules.attendance.service.AttendanceQueryService;
import com.flowora.hr.modules.notification.service.NotificationQueryService;
import com.flowora.hr.modules.profile.service.ProfileDataFacade;
import com.flowora.hr.modules.salary.service.SalaryQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class SelfServiceTools {
    private SelfServiceTools() {}

    private static String month(JsonNode input) {
        String value = input == null ? null : input.path("month").asText(null);
        try { return value == null ? YearMonth.now().toString() : YearMonth.parse(value).toString(); }
        catch (RuntimeException ignored) { return YearMonth.now().toString(); }
    }

    private static BusinessTool.ToolResult result(ObjectMapper json, Object data, String evidence) {
        return new BusinessTool.ToolResult("SUCCESS", json.valueToTree(data), evidence, null);
    }

    @Component
    @RequiredArgsConstructor
    public static class ProfileSummaryTool implements BusinessTool {
        private final ProfileDataFacade profiles;
        private final ObjectMapper json;
        @Override public String code() { return "profile.mySummary"; }
        @Override public String description() { return "本人档案摘要"; }
        @Override public String requiredAuthority() { return "profile:me:view"; }
        @Override public Set<String> supportedRoutes() { return Set.of("/profile"); }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            Map<String, Object> source = profiles.profile(user.employeeId());
            Map<String, Object> data = new LinkedHashMap<>();
            for (String field : List.of("employeeId", "employeeNo", "accountStatus", "status", "hireDate", "version")) data.put(field, source.get(field));
            return result(json, data, "profile:me");
        }
    }

    @Component
    @RequiredArgsConstructor
    public static class AttendanceSummaryTool implements BusinessTool {
        private final AttendanceQueryService attendance;
        private final ObjectMapper json;
        @Override public String code() { return "attendance.mySummary"; }
        @Override public String description() { return "本人月度考勤摘要"; }
        @Override public String requiredAuthority() { return "att:record:view"; }
        @Override public Set<String> requiredAuthorities() { return Set.of("att:record:view", "report:personal:view"); }
        @Override public Set<String> supportedRoutes() { return Set.of("/profile", "/attendance", "/me/attendance"); }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            String month = month(input);
            return result(json, attendance.myMonthlySummary(user.employeeId(), month), "attendance:monthly:" + month);
        }
    }

    @Component
    @RequiredArgsConstructor
    public static class LeaveBalancesTool implements BusinessTool {
        private final AttendanceQueryService attendance;
        private final ObjectMapper json;
        @Override public String code() { return "attendance.myBalances"; }
        @Override public String description() { return "本人假期余额"; }
        @Override public String requiredAuthority() { return "att:leave:apply"; }
        @Override public Set<String> requiredAuthorities() { return Set.of("att:leave:apply", "report:personal:view"); }
        @Override public Set<String> supportedRoutes() { return Set.of("/profile", "/attendance", "/me/attendance"); }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            String month = month(input);
            return result(json, attendance.myBalances(user.employeeId(), YearMonth.parse(month).getYear()), "attendance:balances:" + month);
        }
    }

    @Component
    @RequiredArgsConstructor
    public static class SelfTodosTool implements BusinessTool {
        private final AiTodoFacade todos;
        private final ObjectMapper json;
        @Override public String code() { return "self.todos"; }
        @Override public String description() { return "本人跨模块待办"; }
        @Override public String requiredAuthority() { return "ai:assistant:todo:view"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) { return result(json, todos.currentUserTodos(), "ai:todos"); }
    }

    @Component
    @RequiredArgsConstructor
    public static class PayslipListTool implements BusinessTool {
        private final SalaryQueryService salary;
        private final ObjectMapper json;
        @Override public String code() { return "salary.myPayslips"; }
        @Override public String description() { return "本人工资条状态"; }
        @Override public String requiredAuthority() { return "salary:payslip:view"; }
        @Override public Set<String> supportedRoutes() { return Set.of("/profile", "/salary"); }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            List<Map<String, Object>> values = salary.myPayslips(user.employeeId()).stream().limit(12).map(value -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("payslipId", value.id()); item.put("salaryMonth", value.salaryMonth());
                item.put("publishStatus", value.publishStatus()); item.put("firstReadTime", value.firstReadTime());
                return item;
            }).toList();
            return result(json, values, "salary:myPayslips");
        }
    }

    @Component
    @RequiredArgsConstructor
    public static class NotificationTool implements BusinessTool {
        private final NotificationQueryService notifications;
        private final ObjectMapper json;
        @Override public String code() { return "notification.myUnread"; }
        @Override public String description() { return "本人未读通知"; }
        @Override public String requiredAuthority() { return "notify:message:view"; }
        @Override public ToolResult execute(CurrentUser user, JsonNode input) {
            return result(json, Map.of("unread", notifications.unreadCount(user.userId()), "recent", notifications.recent(user.userId(), 5)), "notification:myUnread");
        }
    }
}
