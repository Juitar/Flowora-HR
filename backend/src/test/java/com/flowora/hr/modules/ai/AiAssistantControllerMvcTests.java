package com.flowora.hr.modules.ai;

import com.flowora.hr.common.config.SecurityConfig;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.modules.ai.controller.AiAssistantController;
import com.flowora.hr.modules.ai.service.AiAssistantService;
import com.flowora.hr.modules.ai.tool.ToolRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AiAssistantController.class)
@Import(SecurityConfig.class)
class AiAssistantControllerMvcTests {
    @Autowired private MockMvc mvc;
    @MockitoBean private AiAssistantService ai;
    @MockitoBean private ToolRegistry tools;
    @MockitoBean private PermissionGuard permissions;

    @Test
    void rejectsAnonymousSessionAccess() throws Exception {
        mvc.perform(get("/api/v1/ai/sessions/9/messages"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "employee-10")
    void returnsNotFoundWhenTheRequestedSessionIsNotOwnedByTheCurrentUser() throws Exception {
        doThrow(new BusinessException(ErrorCodes.NOT_FOUND, "会话不存在")).when(ai).messages(9L);

        mvc.perform(get("/api/v1/ai/sessions/9/messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCodes.NOT_FOUND));
    }
}
