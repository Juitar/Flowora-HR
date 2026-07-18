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

@Component
@RequiredArgsConstructor
public class RuleModelAiIntentClassifier implements AiIntentClassifier {
    private static final double MODEL_CONFIDENCE_THRESHOLD = 0.70D;
    private final LlmGateway gateway;
    private final ObjectMapper objectMapper;

    @Override
    public AiIntentDecision classify(String requestId, String content, PageContext context) {
        AiIntentDecision rule = rule(content);
        if (rule != null) return rule;
        return gateway.complete(requestId, intentPrompt(), content).flatMap(this::modelDecision).orElseGet(AiIntentDecision::general);
    }

    private AiIntentDecision rule(String content) {
        String value = content.toLowerCase(Locale.ROOT);
        if ((value.contains("员工") || value.contains("同事")) && (value.contains("查") || value.contains("找") || value.contains("搜索"))) {
            return employeeSearchDecision(content);
        }
        if (value.contains("员工") && (value.contains("完整度") || value.contains("资料完整"))) return decision(AiIntentType.EMPLOYEE_COMPLETENESS);
        if (value.contains("员工") && (value.contains("变更") || value.contains("异动记录"))) return decision(AiIntentType.EMPLOYEE_CHANGE_SUMMARY);
        if (value.contains("员工") && (value.contains("档案") || value.contains("详情"))) return decision(AiIntentType.EMPLOYEE_SUMMARY);
        if (value.contains("请假") || value.contains("年假") || value.contains("病假") || value.contains("事假") || value.contains("婚假")
                || value.contains("产假") || value.contains("丧假") || value.contains("调休")) return decision(AiIntentType.LEAVE_DRAFT);
        if (value.contains("加班")) return decision(AiIntentType.OVERTIME_DRAFT);
        if (value.contains("补卡")) return decision(AiIntentType.REPAIR_DRAFT);
        if (value.contains("修改资料") || value.contains("改邮箱") || value.contains("改地址") || value.contains("紧急联系人")) return decision(AiIntentType.PROFILE_EDIT_DRAFT);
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

    private AiIntentDecision decision(AiIntentType type) {
        return new AiIntentDecision(type, 1D, objectMapper.createObjectNode(), false);
    }

    private AiIntentDecision employeeSearchDecision(String content) {
        String keyword = content.replaceAll("(?i)请|帮我|帮忙|查一下|查询|搜索|找一下|看看|员工|同事|档案|信息|资料|的|一下|找|查", "")
                .replaceAll("[，。！？、,.!?\\s]", "").trim();
        var slots = objectMapper.createObjectNode();
        if (!keyword.isBlank()) slots.put("keyword", keyword);
        return new AiIntentDecision(AiIntentType.EMPLOYEE_SEARCH, 1D, slots, false);
    }

    private java.util.Optional<AiIntentDecision> modelDecision(String raw) {
        try {
            JsonNode node = objectMapper.readTree(raw);
            AiIntentType type = AiIntentType.valueOf(node.path("intent").asText("GENERAL_QA"));
            double confidence = node.path("confidence").asDouble(0D);
            if (confidence < MODEL_CONFIDENCE_THRESHOLD) return java.util.Optional.empty();
            return java.util.Optional.of(new AiIntentDecision(type, confidence, node.path("slots"), true));
        } catch (Exception ignored) {
            return java.util.Optional.empty();
        }
    }

    private String intentPrompt() {
        return "Return JSON only: {\"intent\": one of NAVIGATE,TODO_SUMMARY,PROFILE_SUMMARY,ATTENDANCE_SUMMARY,LEAVE_BALANCE,APPROVAL_TODOS,MY_APPLICATIONS,PAYSLIP_LIST,EMPLOYEE_SEARCH,EMPLOYEE_SUMMARY,EMPLOYEE_COMPLETENESS,EMPLOYEE_CHANGE_SUMMARY,PROFILE_EDIT_DRAFT,LEAVE_DRAFT,OVERTIME_DRAFT,REPAIR_DRAFT,GENERAL_QA, \"confidence\": number 0..1, \"slots\": object}. For a factual query not covered by an intent, slots.toolCode may only be one of profile.overview,profile.upcomingItems,process.myTodos,process.historySummary,attendance.anomalySummary,attendance.leaveBalance,notification.unreadSummary; no routes, permissions, commands or arbitrary tool names. Employee detail intents require slots.employeeId; employee search may use slots.keyword.";
    }
}
