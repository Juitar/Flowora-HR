package com.flowora.hr.modules.ai.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.common.security.PermissionGuard;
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
    private final AiAssistantService ai;
    private final ToolRegistry tools;
    private final PermissionGuard permissions;

    @GetMapping("/capabilities")
    public Result<Map<String, Object>> capabilities(@RequestParam(required = false) String route) {
        permissions.require("ai:assistant:use");
        return Result.success(Map.of("route", Objects.toString(route, ""), "tools", tools.codes(),
                "availableActions", List.of("ASK", "CREATE_DRAFT")));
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
        return Result.success(ai.pageSuggestions(body.route()));
    }
}
