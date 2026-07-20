package com.flowora.hr.modules.ai.tool;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.system.service.AiSystemReadFacade;
import com.flowora.hr.modules.transfer.service.TransferApplicationService;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class AiNavigationRoutesTests {
    private final ObjectMapper json = new ObjectMapper();
    private final CurrentUser user = new CurrentUser(1L, 2L, "admin", Set.of("emp-flow:transfer:view", "sys:param:manage"));

    @Test
    void usesTheRegisteredTransferDetailRoute() throws Exception {
        BusinessTool tool = new TransferReadTools.InstanceSummaryTool(mock(TransferApplicationService.class), json);

        BusinessTool.ToolResult result = tool.execute(user, json.readTree("{\"processId\":42}"));

        assertEquals("/hr/flows/42", result.allowedActions().getFirst().get("route"));
    }

    @Test
    void usesTheRegisteredSystemConfigRoute() throws Exception {
        BusinessTool tool = new SystemReadTools.ParameterMeaningTool(mock(AiSystemReadFacade.class), json);

        BusinessTool.ToolResult result = tool.execute(user, json.readTree("{\"key\":\"security.password.min-length\"}"));

        assertEquals("/system/configs", result.allowedActions().getFirst().get("route"));
    }
}
