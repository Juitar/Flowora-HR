package com.flowora.hr.modules.ai.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.ai.service.AiAssistantService;
import com.flowora.hr.modules.ai.tool.ToolRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.flowora.hr.modules.ai.controller.AiApiModels.*;

@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class AiAssistantController {
    private static final List<String> SAFE_ROUTES = List.of("/dashboard", "/profile", "/approvals", "/attendance",
            "/salary", "/reports", "/organization", "/system");
    private final AiAssistantService ai;
    private final ToolRegistry tools;
    private final PermissionGuard permissions;
    private final CurrentUserProvider users;

    @GetMapping("/capabilities")
    public Result<Map<String, Object>> capabilities(@RequestParam(required = false) String route) {
        permissions.require("ai:assistant:use");
        String safeRoute = safeRoute(route);
        return Result.success(Map.of("route", safeRoute, "tools", tools.available(users.currentUser(), safeRoute),
                "availableActions", List.of("ASK", "NAVIGATE", "FEEDBACK"),
                "suggestedQuestions", suggestions(safeRoute), "navigationSuggestions", navigationSuggestions(safeRoute),
                "contextVersion", "ai-platform-v1"));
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
        return ai.stream(id, requestId, body.clientMessageId(), body.question(), body.route());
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

    @PostMapping("/todos")
    public Result<Map<String, Object>> todos() {
        permissions.require("ai:assistant:todo:view");
        return Result.success(ai.todos());
    }

    @PostMapping("/page-suggestions")
    public Result<Map<String, Object>> pageSuggestions(@RequestBody RouteRequest body) {
        permissions.require("ai:assistant:use");
        return Result.success(ai.pageSuggestions(safeRoute(body.route())));
    }

    private String safeRoute(String route) {
        String value = Objects.toString(route, "");
        return SAFE_ROUTES.stream().filter(prefix -> routeMatches(value, prefix)).findFirst().orElse("/dashboard");
    }

    private List<Map<String, String>> navigationSuggestions(String route) {
        return List.of(Map.of("type", "NAVIGATE", "route", route, "label", "打开当前模块"));
    }

    private boolean routeMatches(String route, String prefix) {
        return route.equals(prefix) || route.startsWith(prefix + "/");
    }

    private List<String> suggestions(String route) {
        if (route.startsWith("/profile")) return List.of("总结我的个人信息状态", "查看我的待办事项");
        if (route.startsWith("/approvals")) return List.of("总结我的审批待办", "解释当前审批状态");
        return List.of("总结我的今日待办", "这个页面可以做什么");
    }

    private int parseSequence(String lastEventId) {
        if (lastEventId == null || !lastEventId.contains(":")) return 0;
        try { return Integer.parseInt(lastEventId.substring(lastEventId.lastIndexOf(':') + 1)); }
        catch (NumberFormatException ignored) { return 0; }
    }
}
