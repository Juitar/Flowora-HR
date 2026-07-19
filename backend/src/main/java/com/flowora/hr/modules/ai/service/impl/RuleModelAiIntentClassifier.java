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

@Component
@RequiredArgsConstructor
public class RuleModelAiIntentClassifier implements AiIntentClassifier {
    private static final double MODEL_CONFIDENCE_THRESHOLD = 0.70D;
    private final LlmGateway gateway;
    private final ObjectMapper objectMapper;

    @Override
    public AiIntentDecision classify(String requestId, String content, PageContext context) {
        return gateway.complete(requestId, intentPrompt(), content)
                .flatMap(this::modelDecision)
                .orElseGet(AiIntentDecision::general);
    }

    private java.util.Optional<AiIntentDecision> modelDecision(String raw) {
        try {
            JsonNode node = plannerJson(raw);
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

    private JsonNode plannerJson(String raw) throws Exception {
        String value = raw == null ? "" : raw.trim();
        if (value.startsWith("```")) {
            int firstNewline = value.indexOf('\n');
            int closingFence = value.lastIndexOf("```");
            if (firstNewline >= 0 && closingFence > firstNewline) value = value.substring(firstNewline + 1, closingFence).trim();
        }
        try {
            return objectMapper.readTree(value);
        } catch (Exception ignored) {
            int start = value.indexOf('{');
            if (start < 0) throw ignored;
            int depth = 0;
            boolean quoted = false;
            boolean escaped = false;
            for (int index = start; index < value.length(); index++) {
                char current = value.charAt(index);
                if (quoted) {
                    if (escaped) escaped = false;
                    else if (current == '\\') escaped = true;
                    else if (current == '"') quoted = false;
                    continue;
                }
                if (current == '"') quoted = true;
                else if (current == '{') depth++;
                else if (current == '}' && --depth == 0) return objectMapper.readTree(value.substring(start, index + 1));
            }
            throw ignored;
        }
    }

    private String intentPrompt() {
        return "Return one JSON object only, with no Markdown and no prose. Choose exactly one authorized toolCode and slots. The runtime context gives the current date and timezone; use it for relative dates such as today and tomorrow. DATA REQUESTS MUST USE A TOOL, never a generic answer. For an employee's file, profile, archive, detail, change history, completeness, or any request to find an employee by name, surname, employee number, department, or pronoun, choose employee.summary with {employeeQuery:string}; do not choose profile.overview unless the user explicitly asks for their own profile. The system first runs authorized fuzzy employee search: one match opens the requested record, multiple matches return selectable candidates. A standalone lookup list may choose employee.search with {keyword:string}. Any creation of a draft must include operation CREATE: leave uses {\"intent\":\"LEAVE_DRAFT\",\"confidence\":number,\"slots\":{\"operation\":\"CREATE\",\"leaveType\":\"ANNUAL|SICK|PERSONAL|MARRIAGE|MATERNITY|BEREAVEMENT|COMP_TIME\",\"startDate\":\"yyyy-MM-dd\",\"endDate\":\"yyyy-MM-dd\",\"durationHours\":number,\"reason\":string}}. Select SICK for illness or fever. Overtime uses OVERTIME_DRAFT, repair uses REPAIR_DRAFT, and resignation uses {\"intent\":\"RESIGNATION_DRAFT\",\"confidence\":number,\"slots\":{\"operation\":\"CREATE\",\"employeeQuery\":string,\"resignType\":string,\"resignReason\":string,\"detailReason\":string,\"handoverNote\":string}}. Fill fields only from the user's stated facts; do not invent dates, a handover person, IDs, routes, permissions, actions, or unknown tools. When the conversation has an existing resignation draft and the user asks to write or improve its reason, detail, type, date, or handover note, return GENERAL_QA with only those changed fields in slots; the system will update only that draft, never submit it. A status question such as '沈晨的离职办得怎么样' is not a creation command: choose transfer.instanceSummary with employeeQuery 沈晨, never RESIGNATION_DRAFT. Pronouns refer to the most recently discussed employee. employee.completeness and employee.changeSummary accept employeeQuery for a name and the system will search the unique authorized employee before the requested read. org.departmentSummary accepts departmentName. org.mergePreview accepts sourceName and targetName. transfer.instanceSummary accepts a visible processNo or employeeQuery for resignation progress. For non-data conversation return {\"intent\":\"GENERAL_QA\",\"confidence\":number,\"slots\":{}}.";
    }
}
