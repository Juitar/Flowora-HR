package com.flowora.hr.modules.ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class DeepSeekLlmGatewayTests {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void sendsNativeFunctionDefinitionsAndReadsTheSelectedToolCall() throws Exception {
        AtomicReference<String> requestBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/chat/completions", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = """
                    {"choices":[{"message":{"role":"assistant","content":null,"tool_calls":[{"id":"call-1","type":"function","function":{"name":"flowora_employee_summary","arguments":"{\\\"employeeQuery\\\":\\\"林\\\"}"}}]}}]}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try {
            DeepSeekLlmGateway gateway = new DeepSeekLlmGateway(
                    "http://localhost:" + server.getAddress().getPort(), "test-key", "deepseek-chat", Duration.ofSeconds(3));
            var schema = json.readTree("{\"type\":\"object\",\"properties\":{\"employeeQuery\":{\"type\":\"string\"}}}");

            LlmGateway.ToolPlanningResult result = gateway.planTools("r1", "system", "帮我找姓林的员工档案",
                    List.of(new LlmGateway.ToolSpec("flowora_employee_summary", "读取员工档案", schema)));

            assertEquals(LlmGateway.ToolPlanningResult.Status.TOOL_CALL, result.status());
            assertEquals("flowora_employee_summary", result.call().name());
            assertEquals("林", result.call().arguments().path("employeeQuery").asText());
            var sent = json.readTree(requestBody.get());
            assertEquals("auto", sent.path("tool_choice").asText());
            assertEquals("flowora_employee_summary", sent.path("tools").path(0).path("function").path("name").asText());
            assertTrue(sent.path("response_format").isMissingNode());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void allowsPlainTextForDraftFieldExpansion() throws Exception {
        AtomicReference<String> requestBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/chat/completions", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = "{\"choices\":[{\"message\":{\"content\":\"因个人职业规划调整，现申请办理离职手续。\"}}]}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try {
            DeepSeekLlmGateway gateway = new DeepSeekLlmGateway(
                    "http://localhost:" + server.getAddress().getPort(), "test-key", "deepseek-chat", Duration.ofSeconds(3));

            String result = gateway.complete("r2", "只输出润色文本", "跳槽").orElseThrow();

            assertEquals("因个人职业规划调整，现申请办理离职手续。", result);
            JsonNode sent = json.readTree(requestBody.get());
            assertFalse(sent.has("response_format"));
            assertEquals("disabled", sent.path("thinking").path("type").asText());
        } finally {
            server.stop(0);
        }
    }
}
