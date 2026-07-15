package com.flowora.hr.modules.ai.controller;
import com.flowora.hr.common.result.Result; import com.flowora.hr.modules.ai.entity.*; import com.flowora.hr.modules.ai.service.AiAssistantService; import com.flowora.hr.modules.ai.tool.ToolRegistry; import lombok.RequiredArgsConstructor; import org.springframework.http.MediaType; import org.springframework.web.bind.annotation.*; import org.springframework.web.servlet.mvc.method.annotation.SseEmitter; import java.util.*;
@RestController @RequestMapping("/api/v1/ai") @RequiredArgsConstructor public class AiAssistantController { private final AiAssistantService ai; private final ToolRegistry tools;
 @GetMapping("/capabilities") public Result<Map<String,Object>> capabilities(@RequestParam(required=false)String route){return Result.success(Map.of("route",Objects.toString(route,""),"tools",tools.codes(),"availableActions",List.of("ASK","CREATE_DRAFT")));}
 @PostMapping("/sessions") public Result<AiSession> create(@RequestHeader("X-Request-Id")String requestId,@RequestBody Map<String,String> body){return Result.success(ai.createSession(requestId,body.get("title"),body.get("route")));}
 @GetMapping("/sessions") public Result<List<AiSession>> sessions(){return Result.success(ai.sessions());}
 @PatchMapping("/sessions/{id}") public Result<AiSession> updateSession(@PathVariable Long id,@RequestBody Map<String,Object> body){return Result.success(ai.updateSession(id,(String)body.get("title"),(String)body.get("status"),(Integer)body.get("version")));}
 @GetMapping("/sessions/{id}/messages") public Result<List<AiMessage>> messages(@PathVariable Long id){return Result.success(ai.messages(id));}
 @GetMapping("/messages/{id}") public Result<AiMessage> message(@PathVariable Long id){return Result.success(ai.message(id));}
 @PostMapping(value="/sessions/{id}/messages/stream",produces=MediaType.TEXT_EVENT_STREAM_VALUE) public SseEmitter stream(@PathVariable Long id,@RequestHeader("X-Request-Id")String requestId,@RequestBody Map<String,String> body){return ai.stream(id,requestId,body.get("clientMessageId"),body.get("question"),body.get("route"));}
 @PostMapping(value="/messages/{id}/replay",produces=MediaType.TEXT_EVENT_STREAM_VALUE) public SseEmitter replay(@PathVariable Long id,@RequestHeader("X-Request-Id")String requestId){return ai.replay(id,requestId);}
 @PostMapping("/messages/{id}/cancel") public Result<Void> cancel(@PathVariable Long id){ai.cancel(id);return Result.success(null);}
 @PostMapping("/messages/{id}/feedback") public Result<Void> feedback(@PathVariable Long id,@RequestBody Map<String,String> body){ai.feedback(id,body.get("type"),body.get("reason"),body.get("comment"));return Result.success(null);}
 @PostMapping("/action-drafts") public Result<AiActionDraft> draft(@RequestBody Map<String,String> body){return Result.success(ai.createDraft(Long.valueOf(body.get("sessionId")),Long.valueOf(body.get("messageId")),body.get("actionType"),body.get("targetModule"),body.get("riskLevel"),body.get("businessPayload")));}
 @GetMapping("/action-drafts/{id}") public Result<AiActionDraft> draft(@PathVariable Long id){return Result.success(ai.draft(id));}
 @PostMapping("/action-drafts/{id}/adopt") public Result<Map<String,Object>> adopt(@PathVariable Long id,@RequestBody Map<String,Integer> body){return Result.success(ai.adoptDraft(id,body.get("version")));}
 @PostMapping("/action-drafts/{id}/cancel") public Result<Void> cancelDraft(@PathVariable Long id,@RequestBody Map<String,Integer> body){ai.cancelDraft(id,body.get("version"));return Result.success(null);}
 @PostMapping("/todos") public Result<Map<String,Object>> todos(){return Result.success(ai.todos());}
 @PostMapping("/page-suggestions") public Result<Map<String,Object>> pageSuggestions(@RequestBody Map<String,String> body){return Result.success(ai.pageSuggestions(body.get("route")));}
}
