package com.flowora.hr.modules.ai;

import com.flowora.hr.common.config.SecurityConfig;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.ai.controller.AiAssistantController;
import com.flowora.hr.modules.ai.service.AiAssistantService;
import com.flowora.hr.modules.ai.service.AiCallLogService;
import com.flowora.hr.modules.ai.service.AiRuntimeSettings;
import com.flowora.hr.modules.ai.service.PageContext;
import com.flowora.hr.modules.ai.tool.ToolRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AiAssistantController.class)
@Import(SecurityConfig.class)
class AiAssistantControllerMvcTests {
    @Autowired private MockMvc mvc;
    @MockitoBean private AiAssistantService ai;
    @MockitoBean private ToolRegistry tools;
    @MockitoBean private PermissionGuard permissions;
    @MockitoBean private CurrentUserProvider users;
    @MockitoBean private AiRuntimeSettings settings;
    @MockitoBean private AiCallLogService callLogs;

    @BeforeEach
    void setUp() { when(settings.contextMaxChars()).thenReturn(16_384); }

    @Test
    void rejectsAnonymousSessionAccess() throws Exception {
        mvc.perform(get("/api/v1/ai/sessions/9/messages"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "employee-10")
    void returnsNotFoundWhenTheRequestedSessionIsNotOwnedByTheCurrentUser() throws Exception {
        doThrow(new BusinessException(ErrorCodes.NOT_FOUND, "会话不存在")).when(ai).messages(eq(9L), eq(1L), eq(20L));

        mvc.perform(get("/api/v1/ai/sessions/9/messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCodes.NOT_FOUND));
    }

    @Test
    @WithMockUser(username = "employee-10")
    void opensAnEventStreamForAnAuthenticatedUser() throws Exception {
        SseEmitter emitter = new SseEmitter();
        when(ai.stream(eq(9L), eq("request-9"), eq("client-9"), eq("请总结待办"), any(PageContext.class)))
                .thenReturn(emitter);

        mvc.perform(post("/api/v1/ai/sessions/9/messages/stream")
                        .header("X-Request-Id", "request-9")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.TEXT_EVENT_STREAM)
                        .content("{\"clientMessageId\":\"client-9\",\"question\":\"请总结待办\",\"route\":\"/dashboard\"}"))
                .andExpect(request().asyncStarted())
                .andExpect(status().isOk());

        verify(ai).stream(eq(9L), eq("request-9"), eq("client-9"), eq("请总结待办"),
                org.mockito.ArgumentMatchers.<PageContext>argThat(context -> "/dashboard".equals(context.route())
                        && Integer.valueOf(0).equals(context.contextVersion())));
    }

    @Test
    @WithMockUser(username = "employee-10")
    void acceptsCancellationOfAnAssistantMessage() throws Exception {
        mvc.perform(post("/api/v1/ai/messages/12/cancel").header("X-Request-Id", "cancel-12"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.code").value(0));

        verify(ai).cancel(12L);
    }

    @Test
    @WithMockUser(username = "employee-10")
    void filtersPageContextByRouteAllowlist() throws Exception {
        SseEmitter emitter = new SseEmitter();
        when(settings.contextMaxChars()).thenReturn(16_384);
        when(ai.stream(eq(9L), eq("request-context"), eq("client-context"), eq("query"), any(PageContext.class)))
                .thenReturn(emitter);

        mvc.perform(post("/api/v1/ai/sessions/9/messages/stream")
                        .header("X-Request-Id", "request-context")
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(MediaType.TEXT_EVENT_STREAM)
                        .content("""
                                {"clientMessageId":"client-context","question":"query","context":{"route":"/approvals","contextVersion":3,
                                "uiState":{"tab":"mine","token":"secret","salary":1000,"nested":{"phone":"1"}},"entity":{"employeeId":9}}}
                                """))
                .andExpect(request().asyncStarted());

        verify(ai).stream(eq(9L), eq("request-context"), eq("client-context"), eq("query"),
                org.mockito.ArgumentMatchers.<PageContext>argThat(context -> context.entity().isEmpty() && "mine".equals(context.uiState().get("tab"))
                        && !context.uiState().containsKey("token") && !context.uiState().containsKey("salary")));
    }
}
