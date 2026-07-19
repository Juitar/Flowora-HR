package com.flowora.hr.modules.ai.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.ai.service.AiIntentClassifier;
import com.flowora.hr.modules.ai.service.AiIntentDecision;
import com.flowora.hr.modules.ai.service.AiIntentType;
import com.flowora.hr.modules.ai.service.LlmGateway;
import com.flowora.hr.modules.ai.service.PageContext;
import com.flowora.hr.modules.ai.tool.ToolRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class RuleModelAiIntentClassifier implements AiIntentClassifier {
    private static final Set<String> EMPLOYEE_REFERENCE_TOOLS = Set.of(
            "employee.summary", "employee.completeness", "employee.changeSummary",
            "attendance.employeeSummary", "transfer.instanceSummary");
    private static final String LEAVE_DRAFT_FUNCTION = "flowora_draft_leave";
    private static final String OVERTIME_DRAFT_FUNCTION = "flowora_draft_overtime";
    private static final String REPAIR_DRAFT_FUNCTION = "flowora_draft_repair";
    private static final String RESIGNATION_DRAFT_FUNCTION = "flowora_draft_resignation";

    private final LlmGateway gateway;
    private final ObjectMapper objectMapper;
    private final ToolRegistry tools;
    private final CurrentUserProvider users;

    @Override
    public AiIntentDecision classify(String requestId, String content, PageContext context) {
        Map<String, String> functionCodes = new LinkedHashMap<>();
        List<LlmGateway.ToolSpec> definitions = new java.util.ArrayList<>();
        for (ToolRegistry.ToolDefinition definition : tools.available(users.currentUser(), context.route())) {
            String functionName = functionName(definition.code());
            functionCodes.put(functionName, definition.code());
            definitions.add(new LlmGateway.ToolSpec(functionName, definition.description(), plannerSchema(definition)));
        }
        if (users.currentUser().hasAuthority("ai:assistant:draft:create")) addDraftFunctions(definitions);

        LlmGateway.ToolPlanningResult result = gateway.planTools(requestId, plannerPrompt(), content, definitions);
        if (result.status() == LlmGateway.ToolPlanningResult.Status.FAILED) {
            return new AiIntentDecision(AiIntentType.PLANNER_FAILED, 0D, null, true);
        }
        if (result.status() == LlmGateway.ToolPlanningResult.Status.NO_TOOL || result.call() == null) {
            return AiIntentDecision.general();
        }
        return decision(result.call(), functionCodes);
    }

    private AiIntentDecision decision(LlmGateway.ToolCall call, Map<String, String> functionCodes) {
        ObjectNode arguments = call.arguments() instanceof ObjectNode object
                ? object.deepCopy() : objectMapper.createObjectNode();
        AiIntentType draftType = switch (call.name()) {
            case LEAVE_DRAFT_FUNCTION -> AiIntentType.LEAVE_DRAFT;
            case OVERTIME_DRAFT_FUNCTION -> AiIntentType.OVERTIME_DRAFT;
            case REPAIR_DRAFT_FUNCTION -> AiIntentType.REPAIR_DRAFT;
            case RESIGNATION_DRAFT_FUNCTION -> AiIntentType.RESIGNATION_DRAFT;
            default -> null;
        };
        if (draftType != null) {
            arguments.put("operation", "CREATE");
            return new AiIntentDecision(draftType, 1D, arguments, true);
        }
        String toolCode = functionCodes.get(call.name());
        if (toolCode == null) return new AiIntentDecision(AiIntentType.PLANNER_FAILED, 0D, null, true);
        arguments.put("toolCode", toolCode);
        return new AiIntentDecision(AiIntentType.GENERAL_QA, 1D, arguments, true);
    }

    private JsonNode plannerSchema(ToolRegistry.ToolDefinition definition) {
        try {
            ObjectNode schema = (ObjectNode) objectMapper.readTree(definition.inputSchema());
            schema.put("additionalProperties", false);
            if (EMPLOYEE_REFERENCE_TOOLS.contains(definition.code())) {
                ObjectNode properties = schema.withObject("properties");
                properties.set("employeeQuery", objectMapper.createObjectNode()
                        .put("type", "string").put("maxLength", 64)
                        .put("description", "员工姓名、姓氏或工号；不要臆造内部 employeeId"));
                schema.remove("required");
            }
            return schema;
        } catch (Exception exception) {
            throw new IllegalStateException("AI 工具 Schema 无法用于规划: " + definition.code(), exception);
        }
    }

    private void addDraftFunctions(List<LlmGateway.ToolSpec> definitions) {
        definitions.add(new LlmGateway.ToolSpec(LEAVE_DRAFT_FUNCTION, "创建请假预填草稿，不提交申请",
                schema("leaveType", "startDate", "endDate", "durationHours", "reason")));
        definitions.add(new LlmGateway.ToolSpec(OVERTIME_DRAFT_FUNCTION, "创建加班预填草稿，不提交申请",
                schema("startTime", "endTime", "durationHours", "convertType", "reason")));
        definitions.add(new LlmGateway.ToolSpec(REPAIR_DRAFT_FUNCTION, "创建补卡预填草稿，不提交申请",
                schema("repairTime", "checkType", "reason")));
        definitions.add(new LlmGateway.ToolSpec(RESIGNATION_DRAFT_FUNCTION, "为明确指定的员工创建离职预填草稿，不提交申请；查询离职进度时不要调用",
                schema("employeeQuery", "resignDate", "resignType", "resignReason", "detailReason", "handoverNote")));
    }

    private ObjectNode schema(String... fields) {
        ObjectNode schema = objectMapper.createObjectNode().put("type", "object").put("additionalProperties", false);
        ObjectNode properties = schema.putObject("properties");
        for (String field : fields) {
            ObjectNode property = properties.putObject(field);
            if ("durationHours".equals(field)) property.put("type", "number");
            else property.put("type", "string");
        }
        return schema;
    }

    private String functionName(String code) {
        return "flowora_" + code.replace('.', '_');
    }

    private String plannerPrompt() {
        return "你是 Flowora HR 工具规划器。根据对话自行选择最合适的一个 function；业务数据查询必须调用可用 function，普通闲聊才不调用。"
                + "用户只会提供姓名、姓氏、工号、业务单号等可见信息，不得要求或编造内部 ID。"
                + "员工档案、完整度、变更、考勤或离职进度可填写 employeeQuery，系统会先按当前权限模糊搜索；多匹配由界面让用户选择。"
                + "查询已有离职进度必须选择 transfer.instanceSummary，只有明确要求新建/起草离职时才调用离职草稿。"
                + "草稿只预填，绝不提交、审批或生效。相对日期以用户消息中提供的运行时当前日期和 Asia/Shanghai 时区为准。";
    }
}
