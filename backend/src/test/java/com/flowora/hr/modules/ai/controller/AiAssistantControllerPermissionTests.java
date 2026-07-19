package com.flowora.hr.modules.ai.controller;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.ai.service.AiAssistantService;
import com.flowora.hr.modules.ai.tool.ToolRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AiAssistantControllerPermissionTests {
    private final AiAssistantService ai = mock(AiAssistantService.class);
    private final ToolRegistry tools = mock(ToolRegistry.class);

    @Test
    void guardsAssistantDraftAndTodoCapabilitiesBeforeCallingServices() {
        assertDenied(() -> controller("ai:assistant:use").sessions(1, 20, null));
        assertDenied(() -> controller("ai:assistant:draft:create").draft(
                "request-1",
                new AiApiModels.DraftRequest(1L, 2L, "TRANSFER", "TRANSFER", "LOW", "{}")));
        assertDenied(() -> controller("ai:assistant:todo:view").todos());
        assertDenied(() -> controller("ai:assistant:log:view").callLogs(1, 20, null, null, null, null, null));
        verifyNoInteractions(ai, tools);
    }

    private AiAssistantController controller(String deniedPermission) {
        PermissionGuard permissions = mock(PermissionGuard.class);
        doThrow(new BusinessException(ErrorCodes.FORBIDDEN, "denied"))
                .when(permissions).require(deniedPermission);
        return new AiAssistantController(ai, tools, permissions, mock(CurrentUserProvider.class),
                mock(com.flowora.hr.modules.ai.service.AiRuntimeSettings.class),
                mock(com.flowora.hr.modules.ai.service.AiCallLogService.class));
    }

    private void assertDenied(Runnable invocation) {
        assertThatThrownBy(invocation::run).isInstanceOf(BusinessException.class);
    }
}
