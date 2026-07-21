package com.flowora.hr.modules.ai.service;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.function.Consumer;
import java.util.Optional;
public interface LlmGateway {
    void stream(String requestId, String prompt, Consumer<String> onDelta, Consumer<Throwable> onError, Runnable onComplete);

    default void streamWithEvents(String requestId, String prompt, Consumer<Delta> onDelta,
                                  Consumer<Throwable> onError, Runnable onComplete) {
        stream(requestId, prompt, content -> onDelta.accept(new Delta(content, Delta.Type.ANSWER)), onError, onComplete);
    }

    default void streamWithSystemEvents(String requestId, String systemPrompt, String userPrompt,
                                        Consumer<Delta> onDelta, Consumer<Throwable> onError, Runnable onComplete) {
        streamWithEvents(requestId, "[System instructions]\\n" + systemPrompt + "\\n\\n[User message]\\n" + userPrompt,
                onDelta, onError, onComplete);
    }

    default Optional<String> complete(String requestId, String systemPrompt, String userPrompt) {
        return Optional.empty();
    }

    default ToolPlanningResult planTools(String requestId, String systemPrompt, String userPrompt,
                                         List<ToolSpec> tools) {
        return ToolPlanningResult.failed("TOOL_PLANNING_UNSUPPORTED");
    }

    record ToolSpec(String name, String description, JsonNode parameters) {}
    record ToolCall(String name, JsonNode arguments) {}
    record ToolPlanningResult(Status status, ToolCall call, String errorCode) {
        public enum Status { TOOL_CALL, NO_TOOL, FAILED }
        public static ToolPlanningResult call(ToolCall call) { return new ToolPlanningResult(Status.TOOL_CALL, call, null); }
        public static ToolPlanningResult noTool() { return new ToolPlanningResult(Status.NO_TOOL, null, null); }
        public static ToolPlanningResult failed(String errorCode) { return new ToolPlanningResult(Status.FAILED, null, errorCode); }
    }

    record Delta(String content, Type type) {
        public enum Type { THINKING, ANSWER }
    }
}
