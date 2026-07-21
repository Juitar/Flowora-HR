package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.entity.ProcessTask;
import com.flowora.hr.modules.process.mapper.ProcessInstanceMapper;
import com.flowora.hr.modules.process.mapper.ProcessTaskMapper;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProcessAttachmentAccessServiceImplTests {
    private final ProcessInstanceMapper instances = mock(ProcessInstanceMapper.class);
    private final ProcessTaskMapper tasks = mock(ProcessTaskMapper.class);
    private final DataScopeApplicationService dataScopes = mock(DataScopeApplicationService.class);
    private final ProcessAttachmentAccessServiceImpl service =
            new ProcessAttachmentAccessServiceImpl(instances, tasks, dataScopes);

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
    void applicantWithUploadPermissionCanBindWithoutProcessDetailPermission() {
        when(instances.selectById(1L)).thenReturn(instance("RUNNING"));
        CurrentUser applicant = new CurrentUser(10L, 100L, "E10", Set.of("file:upload"));

        assertThat(service.canAccess(applicant, 1L, "bind")).isTrue();
        assertThat(service.canAccess(applicant, 1L, "view")).isFalse();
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
        verifyNoInteractions(dataScopes);
    }

    @Test
    void historicalAssigneeWithoutInstanceViewCannotListOrDownloadAttachments() {
        CurrentUser fileOnlyUser = new CurrentUser(30L, 300L, "E30", Set.of("file:download"));

        assertThat(service.canAccess(fileOnlyUser, 1L, "view")).isFalse();
        assertThat(service.canAccess(fileOnlyUser, 1L, "download")).isFalse();

        verifyNoInteractions(instances, tasks, dataScopes);
    }

    @Test
    void authorizedRoleReadRequiresAnAllowedDataScope() {
        when(instances.selectById(1L)).thenReturn(instance("RUNNING"));
        when(dataScopes.resolve(any())).thenReturn(new DataScopeContext(
                true, "ALL", Set.of(), Set.of(), 1, "ALLOWED"));

        CurrentUser customRoleUser = new CurrentUser(40L, 400L, "E40",
                Set.of("process:instance:view", "custom:role"));
        assertThat(service.canAccess(customRoleUser, 1L, "view")).isTrue();

        when(dataScopes.resolve(any())).thenReturn(new DataScopeContext(
                false, "NONE", Set.of(), Set.of(), 1, "OUT_OF_SCOPE"));
        assertThat(service.canAccess(customRoleUser, 1L, "view")).isFalse();
    }

    @Test
    void unrelatedUserAndDeletedProcessFailClosed() {
        ProcessInstance instance = instance("RUNNING");
        when(instances.selectById(1L)).thenReturn(instance);
        when(dataScopes.resolve(any())).thenReturn(new DataScopeContext(
                false, "NONE", Set.of(), Set.of(), 1, "OUT_OF_SCOPE"));

        assertThat(service.canAccess(user(50L, 500L), 1L, "view")).isFalse();

        instance.setIsDeleted(true);
        assertThat(service.canAccess(user(10L, 100L), 1L, "view")).isFalse();
        assertThat(service.canAccess(user(10L, 100L), 1L, "bind")).isFalse();
    }

    @Test
    void missingScopeIdentityAndUnknownActionFailClosed() {
        when(instances.selectById(1L)).thenReturn(instance("RUNNING"));

        assertThat(service.canAccess(new CurrentUser(40L, null, "E40",
                Set.of("process:instance:view")), 1L, "view")).isFalse();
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
}
