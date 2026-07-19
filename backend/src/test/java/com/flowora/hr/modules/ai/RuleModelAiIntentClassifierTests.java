package com.flowora.hr.modules.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.ai.service.AiIntentType;
import com.flowora.hr.modules.ai.service.LlmGateway;
import com.flowora.hr.modules.ai.service.PageContext;
import com.flowora.hr.modules.ai.service.impl.RuleModelAiIntentClassifier;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RuleModelAiIntentClassifierTests {
    @Test
    void recognizesLeaveBeforeCallingTheModel() {
        LlmGateway gateway = mock(LlmGateway.class);
        RuleModelAiIntentClassifier classifier = new RuleModelAiIntentClassifier(gateway, new ObjectMapper());

        assertEquals(AiIntentType.LEAVE_DRAFT, classifier.classify("r1", "我想申请年假", PageContext.legacy("/profile")).type());
    }

    @Test
    void acceptsOnlyHighConfidenceModelIntent() {
        LlmGateway gateway = mock(LlmGateway.class);
        when(gateway.complete(eq("r1"), anyString(), anyString()))
                .thenReturn(Optional.of("{\"intent\":\"PAYSLIP_LIST\",\"confidence\":0.9,\"slots\":{}}"));
        RuleModelAiIntentClassifier classifier = new RuleModelAiIntentClassifier(gateway, new ObjectMapper());

        assertEquals(AiIntentType.PAYSLIP_LIST, classifier.classify("r1", "我的薪酬明细", PageContext.legacy("/profile")).type());
    }

    @Test
    void fallsBackForInvalidModelOutput() {
        LlmGateway gateway = mock(LlmGateway.class);
        when(gateway.complete(eq("r1"), anyString(), anyString()))
                .thenReturn(Optional.of("not-json"));
        RuleModelAiIntentClassifier classifier = new RuleModelAiIntentClassifier(gateway, new ObjectMapper());

        assertEquals(AiIntentType.GENERAL_QA, classifier.classify("r1", "解释我的情况", PageContext.legacy("/dashboard")).type());
    }

    @Test
    void recognizesEmployeeSearchWithoutUsingTheCurrentPageAsAuthorization() {
        LlmGateway gateway = mock(LlmGateway.class);
        RuleModelAiIntentClassifier classifier = new RuleModelAiIntentClassifier(gateway, new ObjectMapper());

        var result = classifier.classify("r1", "帮我找一下方岳的员工档案", PageContext.legacy("/dashboard"));

        assertEquals(AiIntentType.EMPLOYEE_SEARCH, result.type());
        assertEquals("方岳", result.slots().path("keyword").asText());
    }

    @Test
    void extractsSurnameFragmentsForScopedFuzzyEmployeeSearch() {
        LlmGateway gateway = mock(LlmGateway.class);
        RuleModelAiIntentClassifier classifier = new RuleModelAiIntentClassifier(gateway, new ObjectMapper());

        var result = classifier.classify("r1", "帮我找一下姓“方”的员工的档案", PageContext.legacy("/dashboard"));

        assertEquals(AiIntentType.EMPLOYEE_SEARCH, result.type());
        assertEquals("方", result.slots().path("keyword").asText());
    }

    @Test
    void routesEveryCanonicalReadToolWithoutFallingBackToTheModel() {
        LlmGateway gateway = mock(LlmGateway.class);
        RuleModelAiIntentClassifier classifier = new RuleModelAiIntentClassifier(gateway, new ObjectMapper());
        Map<String, String> prompts = new LinkedHashMap<>();
        prompts.put("auth.mySecuritySummary", "查看我的账号安全情况");
        prompts.put("auth.myLoginSummary", "查看我最近的登录记录");
        prompts.put("permission.myCapabilitySummary", "我当前有哪些系统权限和菜单");
        prompts.put("permission.roleDiffSummary", "比较两个角色的权限差异");
        prompts.put("org.departmentSummary", "查看部门概览");
        prompts.put("org.positionSummary", "查看职位概览");
        prompts.put("org.mergePreview", "预览部门合并影响");
        prompts.put("employee.search", "帮我找一下方岳的员工档案");
        prompts.put("employee.summary", "查看员工档案详情");
        prompts.put("employee.completeness", "查看员工资料完整度");
        prompts.put("employee.changeSummary", "查看员工异动记录");
        prompts.put("transfer.pendingRegularization", "查看待转正员工");
        prompts.put("transfer.instanceSummary", "查看人事流程实例详情");
        prompts.put("transfer.stagnationSummary", "查看停滞的人事流程");
        prompts.put("process.myTodos", "查看我的审批待办");
        prompts.put("process.instanceSummary", "查看审批实例详情");
        prompts.put("process.historySummary", "查看审批历史记录");
        prompts.put("attendance.mySummary", "查看我的本月考勤");
        prompts.put("attendance.employeeSummary", "查看员工考勤");
        prompts.put("attendance.leaveBalance", "查看我的年假余额");
        prompts.put("attendance.anomalySummary", "查看本月考勤异常");
        prompts.put("salary.batchStatus", "查看薪资发放批次状态");
        prompts.put("salary.anomalySummary", "查看薪资异常情况");
        prompts.put("salary.myPayslipStatus", "查看我的工资条状态");
        prompts.put("salary.costSummary", "查看薪资成本汇总");
        prompts.put("profile.overview", "查看我的档案");
        prompts.put("profile.upcomingItems", "查看我即将到来的事项");
        prompts.put("notification.unreadSummary", "查看我的未读通知");
        prompts.put("notification.failureSummary", "查看通知发送失败记录");
        prompts.put("file.metadataSummary", "查看附件元数据");
        prompts.put("file.taskStatus", "查看文件处理任务状态");
        prompts.put("report.metricSummary", "查看报表指标摘要");
        prompts.put("report.trendSummary", "查看近十二个月报表趋势");
        prompts.put("report.exportStatus", "查看报表导出任务状态");
        prompts.put("system.failedJobs", "查看失败的定时任务");
        prompts.put("system.auditAnomalySummary", "查看系统审计异常");
        prompts.put("system.parameterMeaning", "解释系统参数的含义");

        assertEquals(37, prompts.size());
        prompts.forEach((tool, prompt) -> assertEquals(tool, resolvedTool(classifier.classify("r-" + tool, prompt, PageContext.legacy("/dashboard"))), tool));
    }

    @Test
    void readsLeaveBalanceInsteadOfCreatingADraft() {
        LlmGateway gateway = mock(LlmGateway.class);
        RuleModelAiIntentClassifier classifier = new RuleModelAiIntentClassifier(gateway, new ObjectMapper());

        assertEquals("attendance.leaveBalance", resolvedTool(classifier.classify("r1", "查看我的年假余额", PageContext.legacy("/dashboard"))));
    }

    @Test
    void preservesAnExplicitEmployeeIdForEmployeeDetailQueries() {
        LlmGateway gateway = mock(LlmGateway.class);
        RuleModelAiIntentClassifier classifier = new RuleModelAiIntentClassifier(gateway, new ObjectMapper());

        var result = classifier.classify("r1", "查看员工档案详情 499000000000000101", PageContext.legacy("/organization/employees"));

        assertEquals(AiIntentType.EMPLOYEE_SUMMARY, result.type());
        assertEquals(499000000000000101L, result.slots().path("employeeId").asLong());
    }

    private String resolvedTool(com.flowora.hr.modules.ai.service.AiIntentDecision decision) {
        String direct = decision.slots() == null ? "" : decision.slots().path("toolCode").asText("");
        if (!direct.isBlank()) return direct;
        return switch (decision.type()) {
            case TODO_SUMMARY, APPROVAL_TODOS, MY_APPLICATIONS -> "self.todos";
            case PROFILE_SUMMARY -> "profile.overview";
            case ATTENDANCE_SUMMARY -> "attendance.mySummary";
            case LEAVE_BALANCE -> "attendance.leaveBalance";
            case PAYSLIP_LIST -> "salary.myPayslipStatus";
            case EMPLOYEE_SEARCH -> "employee.search";
            case EMPLOYEE_SUMMARY -> "employee.summary";
            case EMPLOYEE_COMPLETENESS -> "employee.completeness";
            case EMPLOYEE_CHANGE_SUMMARY -> "employee.changeSummary";
            default -> "";
        };
    }
}
