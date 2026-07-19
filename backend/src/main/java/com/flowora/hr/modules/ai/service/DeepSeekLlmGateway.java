package com.flowora.hr.modules.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.function.Consumer;
import java.util.Optional;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Handles DeepSeek's OpenAI-compatible SSE fields, including reasoning_content. */
final class DeepSeekLlmGateway implements LlmGateway {
    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final ObjectMapper objectMapper;
    private final HttpClient client;
    private final Duration timeout;

    DeepSeekLlmGateway(String baseUrl, String apiKey, String model, Duration timeout) {
        this.endpoint = baseUrl.replaceAll("/+$", "") + "/chat/completions";
        this.apiKey = apiKey;
        this.model = model;
        this.timeout = timeout;
        this.client = HttpClient.newBuilder().connectTimeout(timeout).build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public void stream(String requestId, String prompt, Consumer<String> onDelta,
                       Consumer<Throwable> onError, Runnable onComplete) {
        streamWithEvents(requestId, prompt, delta -> {
            if (delta.type() == Delta.Type.ANSWER) onDelta.accept(delta.content());
        }, onError, onComplete);
    }

    @Override
    public void streamWithEvents(String requestId, String prompt, Consumer<Delta> onDelta,
                                 Consumer<Throwable> onError, Runnable onComplete) {
        streamWithSystemEvents(requestId, null, prompt, onDelta, onError, onComplete);
    }

    @Override
    public void streamWithSystemEvents(String requestId, String systemPrompt, String userPrompt,
                                       Consumer<Delta> onDelta, Consumer<Throwable> onError, Runnable onComplete) {
        try {
            HttpResponse<Stream<String>> response = client.send(request(systemPrompt, userPrompt, true), HttpResponse.BodyHandlers.ofLines());
            try (Stream<String> lines = response.body()) {
                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    throw new IOException("DeepSeek request failed: HTTP " + response.statusCode() + " "
                            + lines.collect(Collectors.joining(" ")));
                }
                lines.filter(line -> line.startsWith("data:")).forEach(line -> emit(line.substring(5).trim(), onDelta));
            }
            onComplete.run();
        } catch (Throwable exception) {
            onError.accept(exception);
        }
    }

    @Override
    public Optional<String> complete(String requestId, String systemPrompt, String userPrompt) {
        try {
            HttpResponse<String> response = client.send(request(systemPrompt, userPrompt, false), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) return Optional.empty();
            return Optional.ofNullable(objectMapper.readTree(response.body()).path("choices").path(0).path("message").path("content").asText(null));
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    @Override
    public ToolPlanningResult planTools(String requestId, String systemPrompt, String userPrompt,
                                        List<ToolSpec> tools) {
        if (tools == null || tools.isEmpty()) return ToolPlanningResult.noTool();
        try {
            HttpResponse<String> response = client.send(toolRequest(systemPrompt, userPrompt, tools), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return ToolPlanningResult.failed("TOOL_PLANNER_HTTP_" + response.statusCode());
            }
            JsonNode message = objectMapper.readTree(response.body()).path("choices").path(0).path("message");
            JsonNode calls = message.path("tool_calls");
            if (!calls.isArray() || calls.isEmpty()) return ToolPlanningResult.noTool();
            JsonNode function = calls.path(0).path("function");
            String name = function.path("name").asText("").trim();
            String rawArguments = function.path("arguments").asText("{}");
            JsonNode arguments = objectMapper.readTree(rawArguments);
            if (name.isBlank() || !arguments.isObject()) return ToolPlanningResult.failed("TOOL_PLANNER_INVALID_CALL");
            return ToolPlanningResult.call(new ToolCall(name, arguments));
        } catch (Exception exception) {
            return ToolPlanningResult.failed("TOOL_PLANNER_REQUEST_FAILED");
        }
    }

    private HttpRequest toolRequest(String systemPrompt, String userPrompt, List<ToolSpec> tools) throws IOException {
        var messages = objectMapper.createArrayNode();
        messages.add(objectMapper.createObjectNode().put("role", "system").put("content", systemPrompt));
        messages.add(objectMapper.createObjectNode().put("role", "user").put("content", userPrompt));
        var definitions = objectMapper.createArrayNode();
        for (ToolSpec tool : tools) {
            var function = objectMapper.createObjectNode();
            function.put("name", tool.name());
            function.put("description", tool.description());
            function.set("parameters", tool.parameters());
            definitions.add(objectMapper.createObjectNode().put("type", "function").set("function", function));
        }
        var request = objectMapper.createObjectNode();
        request.put("model", model);
        request.put("stream", false);
        request.put("tool_choice", "auto");
        request.put("temperature", 0.1D);
        request.putObject("thinking").put("type", "disabled");
        request.set("messages", messages);
        request.set("tools", definitions);
        return HttpRequest.newBuilder(URI.create(endpoint))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .timeout(timeout)
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(request)))
                .build();
    }

    private HttpRequest request(String systemPrompt, String userPrompt, boolean stream) throws IOException {
        var messages = objectMapper.createArrayNode();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            messages.add(objectMapper.createObjectNode().put("role", "system").put("content", systemPrompt));
        }
        messages.add(objectMapper.createObjectNode().put("role", "user").put("content", userPrompt));
        var request = objectMapper.createObjectNode();
        request.put("model", model);
        request.put("stream", stream);
        request.set("messages", messages);
        if (stream) {
            request.putObject("thinking").put("type", "enabled");
        } else {
            // Planning is machine-to-machine. JSON mode prevents a prose answer from being
            // mistaken for a tool decision and keeps its hidden reasoning out of the response.
            request.putObject("response_format").put("type", "json_object");
            request.putObject("thinking").put("type", "disabled");
            request.put("temperature", 0.1D);
        }
        return HttpRequest.newBuilder(URI.create(endpoint))
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .header("Accept", stream ? "text/event-stream" : "application/json")
                .timeout(timeout)
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(request)))
                .build();
    }

    private void emit(String data, Consumer<Delta> onDelta) {
        if ("[DONE]".equals(data)) return;
        try {
            JsonNode delta = objectMapper.readTree(data).path("choices").path(0).path("delta");
            String thinking = delta.path("reasoning_content").asText(null);
            String answer = delta.path("content").asText(null);
            if (thinking != null && !thinking.isEmpty()) onDelta.accept(new Delta(thinking, Delta.Type.THINKING));
            if (answer != null && !answer.isEmpty()) onDelta.accept(new Delta(answer, Delta.Type.ANSWER));
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot parse DeepSeek stream response", exception);
        }
    }
}
