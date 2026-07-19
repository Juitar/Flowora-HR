package com.flowora.hr.modules.ai.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.ai.entity.AiCallLog;
import com.flowora.hr.modules.ai.service.AiCallLogService;
import com.flowora.hr.modules.ai.service.AiAssistantService;
import com.flowora.hr.modules.ai.service.AiRuntimeSettings;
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
import java.time.LocalDateTime;

import static com.flowora.hr.modules.ai.controller.AiApiModels.*;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class AiAssistantController {
    private static final List<String> SAFE_ROUTES = List.of("/dashboard", "/profile", "/approvals", "/me/attendance", "/attendance",
            "/salary", "/reports", "/organization", "/system", "/hr/flows");
    private final AiAssistantService ai;
    private final ToolRegistry tools;
    private final PermissionGuard permissions;
    private final CurrentUserProvider users;
    private final AiRuntimeSettings settings;
    private final AiCallLogService callLogs;

    @GetMapping("/capabilities")
    public Result<Map<String, Object>> capabilities(@RequestParam(required = false) String route,
                                                     @RequestParam(required = false) String module,
                                                     @RequestParam(required = false) String entityType,
                                                     @RequestParam(required = false) String entityId) {
        permissions.require("ai:assistant:use");
        String safeRoute = safeRoute(route);
        Map<String, Object> suggestions = ai.pageSuggestions(PageContext.legacy(safeRoute));
        List<?> authorizedSuggestions = ((Collection<?>) suggestions.getOrDefault("suggestions", List.of())).stream()
                .filter(item -> item instanceof Map<?, ?> map && authorized(Objects.toString(map.get("requiredPermission"), "")))
                .toList();
        List<String> actions = new ArrayList<>(List.of("ASK", "NAVIGATE", "FEEDBACK"));
        if (users.currentUser().hasAuthority("ai:assistant:draft:create")) actions.add("DRAFT");
        return Result.success(Map.of("route", safeRoute, "tools", tools.available(users.currentUser(), safeRoute),
                "module", Objects.toString(module, moduleOf(safeRoute)), "entityType", Objects.toString(entityType, ""),
                "entityId", safeEntityId(entityId), "availableActions", actions,
                "suggestedQuestions", authorizedSuggestions, "navigationSuggestions", authorizedSuggestions.stream()
                        .filter(item -> item instanceof Map<?, ?> map && "NAVIGATE".equals(map.get("type"))).toList(),
                "contextVersion", suggestions.get("contextVersion")));
    }

    @PostMapping("/sessions")
    public Result<SessionView> create(@RequestHeader("X-Request-Id") String requestId,
                                      @RequestBody CreateSessionRequest body) {
        permissions.require("ai:assistant:use");
        return Result.success(session(ai.createSession(requestId, body.title(), body.route())));
    }

    @GetMapping("/sessions")
    public Result<PageResult<SessionView>> sessions(@RequestParam(defaultValue = "1") long page,
                                                     @RequestParam(defaultValue = "20") long size,
                                                     @RequestParam(required = false) String status) {
        permissions.require("ai:assistant:use");
        return Result.success(mapPage(ai.sessions(validPage(page), validSize(size), status), AiApiModels::session));
    }

    @PatchMapping("/sessions/{id}")
    public Result<SessionView> updateSession(@PathVariable Long id, @RequestHeader("X-Request-Id") String requestId,
                                             @RequestBody UpdateSessionRequest body) {
        permissions.require("ai:assistant:use");
        return Result.success(session(ai.updateSession(id, body.title(), body.status(), body.version())));
    }

    @GetMapping("/sessions/{id}/messages")
    public Result<PageResult<MessageView>> messages(@PathVariable Long id,
                                                     @RequestParam(defaultValue = "1") long page,
                                                     @RequestParam(defaultValue = "20") long size) {
        permissions.require("ai:assistant:use");
        return Result.success(mapPage(ai.messages(id, validPage(page), validSize(size)), AiApiModels::message));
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
    public Result<Void> cancel(@PathVariable Long id, @RequestHeader("X-Request-Id") String requestId) {
        permissions.require("ai:assistant:use");
        ai.cancel(id);
        return Result.success(null);
    }

    @PostMapping("/messages/{id}/feedback")
    public Result<Void> feedback(@PathVariable Long id, @RequestHeader("X-Request-Id") String requestId,
                                 @RequestBody FeedbackRequest body) {
        permissions.require("ai:assistant:use");
        ai.feedback(id, body.resolvedType(), body.resolvedReason(), body.comment());
        return Result.success(null);
    }

    @PostMapping("/action-drafts")
    public Result<DraftView> draft(@RequestHeader("X-Request-Id") String requestId, @RequestBody DraftRequest body) {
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
    public Result<PageResult<DraftView>> drafts(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "20") long size,
                                                @RequestParam(required = false) String status) {
        permissions.require("ai:assistant:use");
        return Result.success(mapPage(ai.drafts(validPage(page), validSize(size), status), AiApiModels::draft));
    }

    @PostMapping("/action-drafts/{id}/adopt")
    public Result<Map<String, Object>> adopt(@PathVariable Long id, @RequestHeader("X-Request-Id") String requestId,
                                             @RequestBody VersionRequest body) {
        permissions.require("ai:assistant:draft:create");
        return Result.success(ai.adoptDraft(id, body.version()));
    }

    @PostMapping("/action-drafts/{id}/cancel")
    public Result<Void> cancelDraft(@PathVariable Long id, @RequestHeader("X-Request-Id") String requestId,
                                    @RequestBody VersionRequest body) {
        permissions.require("ai:assistant:use");
        ai.cancelDraft(id, body.version());
        return Result.success(null);
    }

    @PostMapping("/action-drafts/prefill/consume")
    public Result<Map<String, Object>> consumePrefill(@RequestHeader("X-Request-Id") String requestId,
                                                       @RequestBody PrefillConsumeRequest body) {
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

    @GetMapping("/admin/call-logs")
    public Result<PageResult<AiCallLog>> callLogs(@RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "20") long size,
                                                  @RequestParam(required = false) LocalDateTime startTime,
                                                  @RequestParam(required = false) LocalDateTime endTime,
                                                  @RequestParam(required = false) Long userId,
                                                  @RequestParam(required = false) String module,
                                                  @RequestParam(required = false) String status) {
        permissions.require("ai:assistant:log:view");
        return Result.success(callLogs.page(validPage(page), validSize(size), startTime, endTime, userId, safeModule(module), status));
    }

    private PageContext safeContext(PageContext context) {
        if (context.toString().length() > settings.contextMaxChars()) {
            throw new com.flowora.hr.common.exception.BusinessException(com.flowora.hr.common.exception.ErrorCodes.INVALID_REQUEST, "页面上下文过大");
        }
        String route = safeRoute(context.route());
        return new PageContext(route, truncate(context.module(), 80), truncate(context.pageName(), 160),
                sanitizeMap(context.entity(), allowedKeys(route, "entity")),
                sanitizeMap(context.selection(), allowedKeys(route, "selection")),
                sanitizeMap(context.uiState(), allowedKeys(route, "uiState")),
                Math.max(0, Objects.requireNonNullElse(context.contextVersion(), 0)));
    }

    private String safeRoute(String route) {
        String value = Objects.toString(route, "");
        return SAFE_ROUTES.stream().anyMatch(prefix -> routeMatches(value, prefix)) ? value : "/dashboard";
    }

    private boolean routeMatches(String route, String prefix) {
        return route.equals(prefix) || route.startsWith(prefix + "/");
    }

    private Map<String, Object> sanitizeMap(Map<String, Object> source, Set<String> allowed) {
        if (source == null || source.isEmpty() || allowed.isEmpty()) return Map.of();
        Map<String, Object> result = new LinkedHashMap<>();
        source.entrySet().stream().limit(50).forEach(entry -> {
            if (allowed.contains(entry.getKey()) && !isSensitiveKey(entry.getKey())) result.put(entry.getKey(), sanitizeValue(entry.getValue()));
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
        return settings.sensitiveKeys().stream().anyMatch(normalized::contains);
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

    private Set<String> allowedKeys(String route, String section) {
        if (route.startsWith("/profile/attendance")) return "uiState".equals(section) ? Set.of("month", "selectedDate", "secondaryView") : Set.of();
        if (route.startsWith("/profile")) return "uiState".equals(section) ? Set.of("secondaryView") : Set.of();
        if (route.startsWith("/approvals")) return "uiState".equals(section) ? Set.of("tab", "status", "type", "keyword") : Set.of();
        if (route.matches("/me/attendance/(leaves|overtimes|repairs)/new")) {
            if ("entity".equals(section)) return Set.of("draftRef");
            if ("uiState".equals(section)) return Set.of("formType");
        }
        return Set.of();
    }

    private boolean authorized(String permission) { return permission.isBlank() || users.currentUser().hasAuthority(permission); }
    private String safeEntityId(String entityId) { return entityId != null && entityId.matches("[A-Za-z0-9:_-]{1,80}") ? entityId : ""; }
    private String moduleOf(String route) { String value = route.replaceFirst("^/", ""); int slash = value.indexOf('/'); return slash < 0 ? value : value.substring(0, slash); }
    private String safeModule(String module) { return module != null && module.matches("[a-z][a-z0-9-]{0,30}") ? module : null; }
    private long validPage(long page) { return Math.max(1, page); }
    private long validSize(long size) { return Math.max(1, Math.min(100, size)); }
    private <S, T> PageResult<T> mapPage(PageResult<S> source, java.util.function.Function<S, T> mapper) {
        return new PageResult<>(source.getTotal(), source.getPage(), source.getPageSize(), source.getRecords().stream().map(mapper).toList());
    }
}
