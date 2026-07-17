package com.flowora.hr.modules.ai.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.ai.service.AiAssistantService;
import com.flowora.hr.modules.ai.service.PageContext;
import com.flowora.hr.modules.ai.tool.ToolRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.flowora.hr.modules.ai.controller.AiApiModels.*;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class AiAssistantController {
    private static final List<String> SAFE_ROUTES = List.of("/dashboard", "/profile", "/approvals", "/me/attendance", "/attendance",
            "/salary", "/reports", "/organization", "/system");
    private static final Set<String> SENSITIVE_CONTEXT_KEYS = Set.of("password", "token", "secret", "credential", "authorization",
            "idcard", "identity", "bank", "salary", "phone", "email");
    private final AiAssistantService ai;
    private final ToolRegistry tools;
    private final PermissionGuard permissions;
    private final CurrentUserProvider users;

    @GetMapping("/capabilities")
    public Result<Map<String, Object>> capabilities(@RequestParam(required = false) String route) {
        permissions.require("ai:assistant:use");
        String safeRoute = safeRoute(route);
        Map<String, Object> suggestions = ai.pageSuggestions(PageContext.legacy(safeRoute));
        return Result.success(Map.of("route", safeRoute, "tools", tools.available(users.currentUser(), safeRoute),
                "availableActions", List.of("ASK", "NAVIGATE", "FEEDBACK"),
                "suggestedQuestions", suggestions.get("suggestions"), "navigationSuggestions", List.of(),
                "contextVersion", suggestions.get("contextVersion")));
    }

    @PostMapping("/sessions")
    public Result<SessionView> create(@RequestHeader("X-Request-Id") String requestId,
                                      @RequestBody CreateSessionRequest body) {
        permissions.require("ai:assistant:use");
        return Result.success(session(ai.createSession(requestId, body.title(), body.route())));
    }

    @GetMapping("/sessions")
    public Result<List<SessionView>> sessions() {
        permissions.require("ai:assistant:use");
        return Result.success(ai.sessions().stream().map(AiApiModels::session).toList());
    }

    @PatchMapping("/sessions/{id}")
    public Result<SessionView> updateSession(@PathVariable Long id, @RequestBody UpdateSessionRequest body) {
        permissions.require("ai:assistant:use");
        return Result.success(session(ai.updateSession(id, body.title(), body.status(), body.version())));
    }

    @GetMapping("/sessions/{id}/messages")
    public Result<List<MessageView>> messages(@PathVariable Long id) {
        permissions.require("ai:assistant:use");
        return Result.success(ai.messages(id).stream().map(AiApiModels::message).toList());
    }

    @GetMapping("/messages/{id}")
    public Result<MessageView> message(@PathVariable Long id) {
        permissions.require("ai:assistant:use");
        return Result.success(AiApiModels.message(ai.message(id)));
    }

    @PostMapping(value = "/sessions/{id}/messages/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@PathVariable Long id, @RequestHeader("X-Request-Id") String requestId,
                             @RequestBody StreamRequest body) {
        permissions.require("ai:assistant:use");
        return ai.stream(id, requestId, body.clientMessageId(), body.resolvedContent(), safeContext(body.resolvedContext()));
    }

    @PostMapping(value = "/messages/{id}/replay", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter replay(@PathVariable Long id, @RequestHeader("X-Request-Id") String requestId) {
        permissions.require("ai:assistant:use");
        return ai.replay(id, requestId);
    }

    @PostMapping(value = "/messages/{id}/stream/reconnect", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter reconnect(@PathVariable Long id,
                                @RequestHeader(value = "Last-Event-ID", required = false) String lastEventId,
                                @RequestParam(required = false) Integer afterSequence) {
        permissions.require("ai:assistant:use");
        int sequence = afterSequence == null ? parseSequence(lastEventId) : afterSequence;
        return ai.reconnect(id, sequence);
    }

    @PostMapping("/messages/{id}/cancel")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Result<Void> cancel(@PathVariable Long id) {
        permissions.require("ai:assistant:use");
        ai.cancel(id);
        return Result.success(null);
    }

    @PostMapping("/messages/{id}/feedback")
    public Result<Void> feedback(@PathVariable Long id, @RequestBody FeedbackRequest body) {
        permissions.require("ai:assistant:use");
        ai.feedback(id, body.type(), body.reason(), body.comment());
        return Result.success(null);
    }

    @PostMapping("/action-drafts")
    public Result<DraftView> draft(@RequestBody DraftRequest body) {
        permissions.require("ai:assistant:draft:create");
        return Result.success(AiApiModels.draft(ai.createDraft(body.sessionId(), body.messageId(),
                body.actionType(), body.targetModule(), body.riskLevel(), body.businessPayload())));
    }

    @GetMapping("/action-drafts/{id}")
    public Result<DraftView> draft(@PathVariable Long id) {
        permissions.require("ai:assistant:use");
        return Result.success(AiApiModels.draft(ai.draft(id)));
    }

    @GetMapping("/action-drafts")
    public Result<List<DraftView>> drafts() {
        permissions.require("ai:assistant:use");
        return Result.success(ai.drafts().stream().map(AiApiModels::draft).toList());
    }

    @PostMapping("/action-drafts/{id}/adopt")
    public Result<Map<String, Object>> adopt(@PathVariable Long id, @RequestBody VersionRequest body) {
        permissions.require("ai:assistant:use");
        return Result.success(ai.adoptDraft(id, body.version()));
    }

    @PostMapping("/action-drafts/{id}/cancel")
    public Result<Void> cancelDraft(@PathVariable Long id, @RequestBody VersionRequest body) {
        permissions.require("ai:assistant:use");
        ai.cancelDraft(id, body.version());
        return Result.success(null);
    }

    @PostMapping("/action-drafts/prefill/consume")
    public Result<Map<String, Object>> consumePrefill(@RequestBody PrefillConsumeRequest body) {
        permissions.require("ai:assistant:use");
        return Result.success(ai.consumePrefill(body.prefillToken()));
    }

    @PostMapping("/todos")
    public Result<Map<String, Object>> todos() {
        permissions.require("ai:assistant:todo:view");
        return Result.success(ai.todos());
    }

    @PostMapping("/page-suggestions")
    public Result<Map<String, Object>> pageSuggestions(@RequestBody RouteRequest body) {
        permissions.require("ai:assistant:use");
        return Result.success(ai.pageSuggestions(safeContext(body.resolvedContext())));
    }

    private PageContext safeContext(PageContext context) {
        if (context.toString().length() > 16_384) {
            throw new com.flowora.hr.common.exception.BusinessException(com.flowora.hr.common.exception.ErrorCodes.INVALID_REQUEST, "页面上下文过大");
        }
        return new PageContext(safeRoute(context.route()), truncate(context.module(), 80), truncate(context.pageName(), 160),
                sanitizeMap(context.entity()), sanitizeMap(context.selection()), sanitizeMap(context.uiState()),
                Math.max(0, Objects.requireNonNullElse(context.contextVersion(), 0)));
    }

    private String safeRoute(String route) {
        String value = Objects.toString(route, "");
        return SAFE_ROUTES.stream().filter(prefix -> routeMatches(value, prefix)).findFirst().orElse("/dashboard");
    }

    private boolean routeMatches(String route, String prefix) {
        return route.equals(prefix) || route.startsWith(prefix + "/");
    }

    private Map<String, Object> sanitizeMap(Map<String, Object> source) {
        if (source == null || source.isEmpty()) return Map.of();
        Map<String, Object> result = new LinkedHashMap<>();
        source.entrySet().stream().limit(50).forEach(entry -> {
            if (!isSensitiveKey(entry.getKey())) result.put(entry.getKey(), sanitizeValue(entry.getValue()));
        });
        return result;
    }

    private Object sanitizeValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> nested = new LinkedHashMap<>();
            map.entrySet().stream().limit(20).forEach(entry -> {
                String key = Objects.toString(entry.getKey(), "");
                if (!isSensitiveKey(key)) nested.put(key, sanitizeValue(entry.getValue()));
            });
            return nested;
        }
        if (value instanceof Collection<?> values) {
            List<Object> nested = new ArrayList<>();
            values.stream().limit(20).forEach(item -> nested.add(sanitizeValue(item)));
            return nested;
        }
        return value instanceof String text ? truncate(text, 1_000) : value;
    }

    private boolean isSensitiveKey(String key) {
        String normalized = Objects.toString(key, "").replaceAll("[^A-Za-z0-9]", "").toLowerCase();
        return SENSITIVE_CONTEXT_KEYS.stream().anyMatch(normalized::contains);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private int parseSequence(String lastEventId) {
        if (lastEventId == null || !lastEventId.contains(":")) return 0;
        try { return Integer.parseInt(lastEventId.substring(lastEventId.lastIndexOf(':') + 1)); }
        catch (NumberFormatException ignored) { return 0; }
    }
}
