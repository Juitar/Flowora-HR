package com.flowora.hr.modules.ai.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.ai.service.AiIntentClassifier;
import com.flowora.hr.modules.ai.service.AiIntentDecision;
import com.flowora.hr.modules.ai.service.AiIntentType;
import com.flowora.hr.modules.ai.service.LlmGateway;
import com.flowora.hr.modules.ai.service.PageContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class RuleModelAiIntentClassifier implements AiIntentClassifier {
    private static final double MODEL_CONFIDENCE_THRESHOLD = 0.70D;
    private final LlmGateway gateway;
    private final ObjectMapper objectMapper;

    @Override
    public AiIntentDecision classify(String requestId, String content, PageContext context) {
        return gateway.complete(requestId, intentPrompt(), content).flatMap(this::modelDecision).orElseGet(AiIntentDecision::general);
    }

    private AiIntentDecision rule(String content) {
        String value = content.toLowerCase(Locale.ROOT);
        AiIntentDecision tool = readToolDecision(content, value);
        if (tool != null) return tool;
        if (((value.contains("员工") || value.contains("同事")) && (value.contains("找") || value.contains("搜索")
                || (value.contains("查") && !containsAny(value, "完整度", "资料完整", "变更", "异动记录", "详情"))))
                || ((value.contains("找") || value.contains("搜索")) && isLikelyChineseNameQuery(content))) {
            return employeeSearchDecision(content);
        }
        if (value.contains("员工") && (value.contains("完整度") || value.contains("资料完整"))) return employeeDecision(AiIntentType.EMPLOYEE_COMPLETENESS, content);
        if (value.contains("员工") && (value.contains("变更") || value.contains("异动记录"))) return employeeDecision(AiIntentType.EMPLOYEE_CHANGE_SUMMARY, content);
        if (value.contains("员工") && (value.contains("档案") || value.contains("详情"))) return employeeDecision(AiIntentType.EMPLOYEE_SUMMARY, content);
        if ((value.contains("申请") || value.contains("准备")) && (value.contains("请假") || value.contains("年假") || value.contains("病假") || value.contains("事假") || value.contains("婚假")
                || value.contains("产假") || value.contains("丧假") || value.contains("调休"))) return decision(AiIntentType.LEAVE_DRAFT);
        if ((value.contains("申请") || value.contains("准备")) && value.contains("加班")) return decision(AiIntentType.OVERTIME_DRAFT);
        if ((value.contains("申请") || value.contains("准备")) && value.contains("补卡")) return decision(AiIntentType.REPAIR_DRAFT);
        if ((value.contains("修改") || value.contains("更新")) && (value.contains("资料") || value.contains("邮箱") || value.contains("地址") || value.contains("紧急联系人"))) return decision(AiIntentType.PROFILE_EDIT_DRAFT);
        if (value.contains("待办") || value.contains("待处理")) return decision(AiIntentType.TODO_SUMMARY);
        if (value.contains("假期余额") || value.contains("剩余年假") || value.contains("剩余调休")) return decision(AiIntentType.LEAVE_BALANCE);
        if (value.contains("考勤") || value.contains("迟到") || value.contains("早退")) return decision(AiIntentType.ATTENDANCE_SUMMARY);
        if (value.contains("审批待办")) return decision(AiIntentType.APPROVAL_TODOS);
        if (value.contains("我的申请") || value.contains("申请进度")) return decision(AiIntentType.MY_APPLICATIONS);
        if (value.contains("工资条")) return decision(AiIntentType.PAYSLIP_LIST);
        if (value.contains("个人资料") || value.contains("我的档案")) return decision(AiIntentType.PROFILE_SUMMARY);
        if (value.contains("去") && (value.contains("页面") || value.contains("中心"))) return decision(AiIntentType.NAVIGATE);
        return null;
    }

    /**
     * Read tools are deliberately selected by deterministic language signals first. The model is
     * still useful for general conversation, but it must not silently substitute a nearby tool.
     */
    private AiIntentDecision readToolDecision(String content, String value) {
        if (containsAny(value, "账号安全", "安全设置", "二次验证")) return tool("auth.mySecuritySummary");
        if (containsAny(value, "登录记录", "最近登录", "登录摘要")) return tool("auth.myLoginSummary");
        if (containsAny(value, "我的权限", "系统权限", "菜单权限", "能力摘要")) return tool("permission.myCapabilitySummary");
        if (containsAny(value, "角色差异", "权限差异", "比较角色")) return toolWithIds("permission.roleDiffSummary", content, "leftRoleId", "rightRoleId");
        if (containsAny(value, "部门合并", "合并部门")) return toolWithIds("org.mergePreview", content, "sourceId", "targetId");
        if (containsAny(value, "部门概览", "部门摘要", "部门详情")) return toolWithId("org.departmentSummary", content, "departmentId");
        if (containsAny(value, "职位概览", "职位摘要", "职位详情")) return toolWithId("org.positionSummary", content, "positionId");
        if (containsAny(value, "待转正", "待转正员工")) return tool("transfer.pendingRegularization");
        if (containsAny(value, "停滞流程", "流程停滞", "停滞的人事")) return tool("transfer.stagnationSummary");
        if (containsAny(value, "人事流程实例", "异动流程详情", "入转调离详情")) return toolWithId("transfer.instanceSummary", content, "processId");
        if (containsAny(value, "审批待办", "我的审批待办")) return tool("process.myTodos");
        if (containsAny(value, "审批历史", "已办审批", "审批记录")) return tool("process.historySummary");
        if (containsAny(value, "审批实例", "审批详情")) return toolWithId("process.instanceSummary", content, "instanceId");
        if (containsAny(value, "假期余额", "剩余年假", "剩余调休", "年假余额")) return tool("attendance.leaveBalance");
        if (containsAny(value, "考勤异常", "迟到", "早退")) return tool("attendance.anomalySummary");
        if (containsAny(value, "员工考勤", "他人考勤", "某员工考勤")) return toolWithId("attendance.employeeSummary", content, "employeeId");
        if (containsAny(value, "我的考勤", "本月考勤", "考勤摘要")) return tool("attendance.mySummary");
        if (containsAny(value, "薪资批次", "发薪批次", "发放批次")) return tool("salary.batchStatus");
        if (containsAny(value, "薪资异常", "工资异常")) return tool("salary.anomalySummary");
        if (containsAny(value, "工资条", "薪酬单")) return tool("salary.myPayslipStatus");
        if (containsAny(value, "薪资成本", "人力成本")) return tool("salary.costSummary");
        if (containsAny(value, "即将到来", "近期事项", "未来事项")) return tool("profile.upcomingItems");
        if (containsAny(value, "个人资料", "我的档案", "我的信息")) return tool("profile.overview");
        if (containsAny(value, "未读通知", "我的通知")) return tool("notification.unreadSummary");
        if (containsAny(value, "通知失败", "发送失败通知", "通知发送失败")) return tool("notification.failureSummary");
        if (containsAny(value, "附件元数据", "文件元数据")) return toolWithId("file.metadataSummary", content, "fileId");
        if (containsAny(value, "文件任务", "文件处理状态", "文件处理任务")) return toolWithId("file.taskStatus", content, "fileId");
        if (containsAny(value, "报表指标", "指标摘要")) return tool("report.metricSummary");
        if (containsAny(value, "报表趋势", "趋势报表")) return tool("report.trendSummary");
        if (containsAny(value, "导出任务", "导出状态")) return tool("report.exportStatus");
        if (containsAny(value, "失败任务", "失败的定时任务")) return tool("system.failedJobs");
        if (containsAny(value, "审计异常", "系统异常审计")) return tool("system.auditAnomalySummary");
        if (containsAny(value, "参数含义", "系统参数")) return toolWithKey("system.parameterMeaning", content);
        return null;
    }

    private AiIntentDecision tool(String code) {
        var slots = objectMapper.createObjectNode();
        slots.put("toolCode", code);
        return new AiIntentDecision(AiIntentType.GENERAL_QA, 1D, slots, false);
    }

    private AiIntentDecision employeeDecision(AiIntentType type, String content) {
        var slots = objectMapper.createObjectNode();
        Long id = ids(content).stream().findFirst().orElse(null);
        if (id != null) slots.put("employeeId", id);
        return new AiIntentDecision(type, 1D, slots, false);
    }

    private AiIntentDecision toolWithId(String code, String content, String field) {
        var decision = tool(code);
        Long id = ids(content).stream().findFirst().orElse(null);
        if (id != null) ((com.fasterxml.jackson.databind.node.ObjectNode) decision.slots()).put(field, id);
        return decision;
    }

    private AiIntentDecision toolWithIds(String code, String content, String left, String right) {
        var decision = tool(code);
        var values = ids(content);
        if (!values.isEmpty()) ((com.fasterxml.jackson.databind.node.ObjectNode) decision.slots()).put(left, values.get(0));
        if (values.size() > 1) ((com.fasterxml.jackson.databind.node.ObjectNode) decision.slots()).put(right, values.get(1));
        return decision;
    }

    private AiIntentDecision toolWithKey(String code, String content) {
        var decision = tool(code);
        Matcher matcher = Pattern.compile("(?:参数|key)\\s*[：:=]?\\s*([A-Za-z][A-Za-z0-9_.-]{1,63})", Pattern.CASE_INSENSITIVE).matcher(content);
        if (matcher.find()) ((com.fasterxml.jackson.databind.node.ObjectNode) decision.slots()).put("key", matcher.group(1));
        return decision;
    }

    private java.util.List<Long> ids(String content) {
        Matcher matcher = Pattern.compile("(?<!\\d)(\\d{1,19})(?!\\d)").matcher(content);
        java.util.List<Long> values = new java.util.ArrayList<>();
        while (matcher.find() && values.size() < 2) {
            try { values.add(Long.parseLong(matcher.group(1))); } catch (NumberFormatException ignored) { }
        }
        return values;
    }

    private boolean containsAny(String value, String... terms) {
        for (String term : terms) if (value.contains(term)) return true;
        return false;
    }

    private AiIntentDecision decision(AiIntentType type) {
        return new AiIntentDecision(type, 1D, objectMapper.createObjectNode(), false);
    }

    private AiIntentDecision employeeSearchDecision(String content) {
        String keyword = employeeSearchKeyword(content);
        var slots = objectMapper.createObjectNode();
        if (!keyword.isBlank()) slots.put("keyword", keyword);
        return new AiIntentDecision(AiIntentType.EMPLOYEE_SEARCH, 1D, slots, false);
    }

    private String employeeSearchKeyword(String content) {
        return content.replaceAll("(?i)请|帮我|帮忙|查一下|查询|搜索|找一下|看看|员工|同事|档案|信息|资料|的|一下|找|查", "")
                // Treat \"姓‘方’\" as the searchable name fragment, not the literal text \"姓方\".
                .replaceAll("[，。！？、,.!?\\s“”‘’\\\"']", "")
                .replaceFirst("^姓", "").replaceFirst("[啊呀呢嘛吧]+$", "").trim();
    }

    private boolean isLikelyChineseNameQuery(String content) {
        return employeeSearchKeyword(content).matches("[\\p{IsHan}]{2,4}");
    }

    private java.util.Optional<AiIntentDecision> modelDecision(String raw) {
        try {
            JsonNode node = objectMapper.readTree(raw);
            double confidence = node.path("confidence").asDouble(0D);
            if (confidence < MODEL_CONFIDENCE_THRESHOLD) return java.util.Optional.empty();
            String toolCode = node.path("toolCode").asText("").trim();
            if (!toolCode.isBlank()) {
                if (!toolCode.matches("[a-z]+(?:\\.[A-Za-z][A-Za-z0-9]*)+")) return java.util.Optional.empty();
                var slots = node.path("slots").isObject() ? ((com.fasterxml.jackson.databind.node.ObjectNode) node.path("slots")).deepCopy() : objectMapper.createObjectNode();
                slots.put("toolCode", toolCode);
                return java.util.Optional.of(new AiIntentDecision(AiIntentType.GENERAL_QA, confidence, slots, true));
            }
            AiIntentType type = AiIntentType.valueOf(node.path("intent").asText("GENERAL_QA"));
            return java.util.Optional.of(new AiIntentDecision(type, confidence, node.path("slots"), true));
        } catch (Exception ignored) {
            return java.util.Optional.empty();
        }
    }

    private String intentPrompt() {
        return "Return JSON only. For a data request, choose exactly one toolCode from: auth.mySecuritySummary,auth.myLoginSummary,permission.myCapabilitySummary,permission.roleDiffSummary,org.departmentSummary,org.positionSummary,org.mergePreview,employee.search,employee.summary,employee.completeness,employee.changeSummary,transfer.pendingRegularization,transfer.instanceSummary,transfer.stagnationSummary,process.myTodos,process.instanceSummary,process.historySummary,attendance.mySummary,attendance.employeeSummary,attendance.leaveBalance,attendance.anomalySummary,salary.batchStatus,salary.anomalySummary,salary.myPayslipStatus,salary.costSummary,profile.overview,profile.upcomingItems,notification.unreadSummary,notification.failureSummary,file.metadataSummary,file.taskStatus,report.metricSummary,report.trendSummary,report.exportStatus,system.failedJobs,system.auditAnomalySummary,system.parameterMeaning. Return {\"toolCode\":string,\"confidence\":number,\"slots\":object}. For a request to prepare a resignation application, return {\"intent\":\"RESIGNATION_DRAFT\",\"confidence\":number,\"slots\":{\"employeeQuery\":string}}. employeeQuery must be the employee name or employee number from the current request or clear recent conversation; pronouns such as '他' and '该员工' refer to the most recently discussed employee. Do not invent an employee ID. employee.search requires slots.keyword: copy the employee name or employee number explicitly mentioned by the user; for example '帮我找陆川' must return {\"toolCode\":\"employee.search\",\"confidence\":0.95,\"slots\":{\"keyword\":\"陆川\"}}. Extract only explicit or conversationally clear parameters; use employee.search for an employee name before a detail workflow. For non-data conversation return {\"intent\":\"GENERAL_QA\",\"confidence\":number,\"slots\":{}}. Never invent routes, permissions, IDs, actions, or tools.";
    }
}
