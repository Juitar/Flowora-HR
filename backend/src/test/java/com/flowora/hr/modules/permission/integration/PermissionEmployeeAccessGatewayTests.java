package com.flowora.hr.modules.permission.integration;

import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.model.FieldPermissionDecision;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.permission.service.FieldPermissionService;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PermissionEmployeeAccessGatewayTests {
    @Test
    void usesSelfFieldResourceOnlyForTheCurrentEmployee() {
        CurrentUserProvider users = mock(CurrentUserProvider.class);
        DataScopeApplicationService scopes = mock(DataScopeApplicationService.class);
        FieldPermissionService fields = mock(FieldPermissionService.class);
        when(users.currentUser()).thenReturn(new CurrentUser(1L, 100L, "user", Set.of()));
        when(scopes.resolve(any())).thenReturn(new DataScopeContext(
                true, "ALL", Set.of(), Set.of(), 1, null));
        when(fields.decideFields(eq(1L), anyString(), anySet()))
                .thenReturn(new FieldPermissionDecision(Map.of(), 1));
        PermissionEmployeeAccessGateway gateway = new PermissionEmployeeAccessGateway(users, scopes, fields);

        gateway.resolve("emp:detail:view", 100L);
        gateway.resolve("emp:detail:view", 200L);

        verify(fields).decideFields(eq(1L), eq("employee.detail.self"), anySet());
        verify(fields).decideFields(eq(1L), eq("employee.detail"), anySet());
    }
}
