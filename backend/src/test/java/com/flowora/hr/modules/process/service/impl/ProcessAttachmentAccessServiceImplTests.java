package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.model.PermissionContext;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.permission.service.PermissionApplicationService;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.entity.ProcessTask;
import com.flowora.hr.modules.process.mapper.ProcessInstanceMapper;
import com.flowora.hr.modules.process.mapper.ProcessTaskMapper;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProcessAttachmentAccessServiceImplTests {
    private final ProcessInstanceMapper instances = mock(ProcessInstanceMapper.class);
    private final ProcessTaskMapper tasks = mock(ProcessTaskMapper.class);
    private final PermissionApplicationService permissions = mock(PermissionApplicationService.class);
    private final DataScopeApplicationService dataScopes = mock(DataScopeApplicationService.class);
    private final ProcessAttachmentAccessServiceImpl service =
            new ProcessAttachmentAccessServiceImpl(instances, tasks, permissions, dataScopes);

    @Test
    void applicantCanReadAndBindOnlyWhileProcessIsRunning() {
        ProcessInstance instance = instance("RUNNING");
        when(instances.selectById(1L)).thenReturn(instance);

        assertThat(service.canAccess(user(10L, 100L), 1L, "view")).isTrue();
        assertThat(service.canAccess(user(10L, 100L), 1L, "bind")).isTrue();

        instance.setStatus("APPROVED");
        assertThat(service.canAccess(user(10L, 100L), 1L, "view")).isTrue();
        assertThat(service.canAccess(user(10L, 100L), 1L, "bind")).isFalse();
        assertThat(service.canAccess(user(10L, 100L), 1L, "delete")).isFalse();
    }

    @Test
    void currentAndHistoricalAssigneesCanRead() {
        when(instances.selectById(1L)).thenReturn(instance("RUNNING"));
        ProcessTask task = new ProcessTask();
        task.setAssigneeUserId(20L);
        when(tasks.selectCurrentByInstance(1L)).thenReturn(task);
        when(tasks.countByInstanceAndAssignee(1L, 30L)).thenReturn(1L);

        assertThat(service.canAccess(user(20L, 200L), 1L, "preview")).isTrue();
        assertThat(service.canAccess(user(30L, 300L), 1L, "download")).isTrue();
        verifyNoInteractions(permissions, dataScopes);
    }

    @Test
    void historicalAssigneeWithoutInstanceViewCannotListOrDownloadAttachments() {
        CurrentUser fileOnlyUser = new CurrentUser(30L, 300L, "E30", Set.of("file:download"));

        assertThat(service.canAccess(fileOnlyUser, 1L, "view")).isFalse();
        assertThat(service.canAccess(fileOnlyUser, 1L, "download")).isFalse();

        verifyNoInteractions(instances, tasks, permissions, dataScopes);
    }

    @Test
    void hrReadRequiresAnAllowedDataScope() {
        when(instances.selectById(1L)).thenReturn(instance("RUNNING"));
        when(permissions.getPermissionContext(40L)).thenReturn(context(40L, 400L, "HR_SPECIALIST"));
        when(dataScopes.resolve(any())).thenReturn(new DataScopeContext(
                true, "ALL", Set.of(), Set.of(), 1, "ALLOWED"));

        assertThat(service.canAccess(user(40L, 400L), 1L, "view")).isTrue();

        when(dataScopes.resolve(any())).thenReturn(new DataScopeContext(
                false, "NONE", Set.of(), Set.of(), 1, "OUT_OF_SCOPE"));
        assertThat(service.canAccess(user(40L, 400L), 1L, "view")).isFalse();
    }

    @Test
    void unrelatedUserAndDeletedProcessFailClosed() {
        ProcessInstance instance = instance("RUNNING");
        when(instances.selectById(1L)).thenReturn(instance);
        when(permissions.getPermissionContext(50L)).thenReturn(context(50L, 500L, "EMPLOYEE"));

        assertThat(service.canAccess(user(50L, 500L), 1L, "view")).isFalse();
        verifyNoInteractions(dataScopes);

        instance.setIsDeleted(true);
        assertThat(service.canAccess(user(10L, 100L), 1L, "view")).isFalse();
        assertThat(service.canAccess(user(10L, 100L), 1L, "bind")).isFalse();
    }

    @Test
    void inconsistentIdentityAndUnknownActionFailClosed() {
        when(instances.selectById(1L)).thenReturn(instance("RUNNING"));
        when(permissions.getPermissionContext(40L)).thenReturn(context(40L, 999L, "HR_SPECIALIST"));

        assertThat(service.canAccess(user(40L, 400L), 1L, "view")).isFalse();
        assertThat(service.canAccess(user(40L, 400L), 1L, "share")).isFalse();
        verifyNoInteractions(dataScopes);
    }

    private ProcessInstance instance(String status) {
        ProcessInstance instance = new ProcessInstance();
        instance.setId(1L);
        instance.setApplicantUserId(10L);
        instance.setApplicantEmployeeId(100L);
        instance.setBusinessModule("ATTENDANCE");
        instance.setRouteNodeKeys("DEPARTMENT_MANAGER,HR_SPECIALIST");
        instance.setStatus(status);
        instance.setIsDeleted(false);
        return instance;
    }

    private CurrentUser user(Long userId, Long employeeId) {
        return new CurrentUser(userId, employeeId, "E" + userId, Set.of("process:instance:view"));
    }

    private PermissionContext context(Long userId, Long employeeId, String role) {
        return new PermissionContext(userId, employeeId, List.of(role), Set.of("process:instance:view"),
                "ALL", 1, List.of());
    }
}
