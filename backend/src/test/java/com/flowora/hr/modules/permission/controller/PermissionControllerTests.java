package com.flowora.hr.modules.permission.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.permission.model.PermissionContext;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.permission.service.PermissionManagementService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PermissionControllerTests {
    private final PermissionApplicationService permissions = mock(PermissionApplicationService.class);
    private final PermissionController controller =
            new PermissionController(permissions, mock(PermissionManagementService.class));
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void serializesBusinessIdsLargerThanJavaScriptSafeIntegerAsStrings() throws Exception {
        long userId = 9007199254740993L;
        long employeeId = 9007199254740995L;
        when(permissions.getPermissionContext(userId)).thenReturn(new PermissionContext(
                userId, employeeId, List.of("EMPLOYEE"), Set.of("process:task:list"),
                "SELF", 3, List.of()));
        AuthPrincipal principal = new AuthPrincipal(userId, employeeId, "E001", "员工",
                1, List.of("EMPLOYEE"), Set.of("process:task:list"));

        JsonNode data = objectMapper.readTree(objectMapper.writeValueAsString(
                controller.current(principal))).path("data");

        assertThat(data.path("userId").isTextual()).isTrue();
        assertThat(data.path("userId").textValue()).isEqualTo("9007199254740993");
        assertThat(data.path("employeeId").isTextual()).isTrue();
        assertThat(data.path("employeeId").textValue()).isEqualTo("9007199254740995");
    }

    @Test
    void keepsMissingEmployeeIdAsNullAtTheHttpBoundary() throws Exception {
        when(permissions.getPermissionContext(1L)).thenReturn(new PermissionContext(
                1L, null, List.of(), Set.of(), "NONE", 0, List.of()));
        AuthPrincipal principal = new AuthPrincipal(1L, null, "admin", "管理员",
                1, List.of(), Set.of());

        JsonNode data = objectMapper.readTree(objectMapper.writeValueAsString(
                controller.current(principal))).path("data");

        assertThat(data.path("employeeId").isNull()).isTrue();
    }
}
