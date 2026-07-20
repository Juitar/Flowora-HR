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
    private static final String NO_AUTHORIZED_TOOL_FUNCTION = "flowora_no_authorized_tool";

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
        definitions.add(new LlmGateway.ToolSpec(NO_AUTHORIZED_TOOL_FUNCTION,
                "当用户提出业务或系统数据查询，但当前列表没有能直接回答的已授权 function 时调用；不能用于普通闲聊",
                schema()));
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
        if (NO_AUTHORIZED_TOOL_FUNCTION.equals(call.name())) {
            return new AiIntentDecision(AiIntentType.TOOL_UNAVAILABLE, 1D, arguments, true);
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
                addEmployeeDiscriminatorProperties(properties);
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
        ObjectNode resignationSchema = schema("employeeQuery", "employeeNo", "departmentName", "positionName",
                "resignDate", "resignType", "resignReason", "detailReason", "handoverNote");
        addEmployeeDiscriminatorProperties(resignationSchema.withObject("properties"));
        ObjectNode resignationProperties = resignationSchema.withObject("properties");
        resignationProperties.withObject("employeeQuery")
                .put("description", "员工姓名、姓氏或可见工号；结合最近对话中的候选员工填写，禁止填写内部 employeeId");
        resignationProperties.withObject("resignReason").putArray("enum").add("VOLUNTARY").add("INVOLUNTARY");
        resignationProperties.withObject("resignReason")
                .put("description", "离职原因分类：员工主动提出为 VOLUNTARY，组织提出为 INVOLUNTARY；不确定时不填写");
        resignationProperties.withObject("resignType")
                .put("description", "用户明确说明的具体离职类型；不得填写 VOLUNTARY、INVOLUNTARY、主动离职或非自愿离职，不确定时不填写");
        resignationProperties.withObject("detailReason")
                .put("description", "用户表达的具体原因，可先保留简短原意；服务端会在不添加事实的前提下润色");
        definitions.add(new LlmGateway.ToolSpec(RESIGNATION_DRAFT_FUNCTION,
                "为员工创建或续写离职申请预填草稿，不提交申请。明确要求发起、办理、起草、写离职申请时直接调用本函数，"
                        + "本函数会自行完成授权员工查询和消歧，不要先调用 employee.search 或 employee.summary；查询已有离职进度时不要调用",
                resignationSchema));
    }

    private void addEmployeeDiscriminatorProperties(ObjectNode properties) {
        properties.set("employeeNo", objectMapper.createObjectNode().put("type", "string").put("maxLength", 64)
                .put("description", "用户可见的员工工号；仅在对话中出现时填写"));
        properties.set("departmentName", objectMapper.createObjectNode().put("type", "string").put("maxLength", 64)
                .put("description", "用于区分同名员工的部门名称，例如总公司；结合最近候选列表填写"));
        properties.set("positionName", objectMapper.createObjectNode().put("type", "string").put("maxLength", 64)
                .put("description", "用于区分同名员工的职位名称，例如 CEO；结合最近候选列表填写"));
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
                + "员工档案、完整度、变更、考勤或离职进度可填写 employeeQuery，系统会先按当前权限模糊搜索；可用 employeeNo、departmentName、positionName 区分同名候选。"
                + "必须结合最近对话理解代词和候选选择，例如‘总公司的，给他写离职申请’应保留上文姓名并填写 departmentName。"
                + "明确要求发起、办理、起草、写离职申请时必须直接选择 flowora_draft_resignation；它会自行查询员工，禁止先选 employee.search 或 employee.summary。"
                + "只有查询已有离职进度时选择 transfer.instanceSummary，绝不能因此新建离职草稿。"
                + "每个 function 必须直接回答用户当前问题。permission.myCapabilitySummary 只可用于用户明确询问本人角色、权限、菜单或数据范围，绝不能作为其他系统、审计、业务或管理查询无权限时的兜底。"
                + "当用户提出业务或系统数据查询、但当前 function 列表没有能直接回答的已授权工具时，必须调用 flowora_no_authorized_tool；不要为了给出答案调用无关工具、猜测数据或改答权限摘要。普通闲聊不调用该 function。"
                + "草稿只预填，绝不提交、审批或生效。相对日期以用户消息中提供的运行时当前日期和 Asia/Shanghai 时区为准。";
    }
}
