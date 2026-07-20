package com.flowora.hr.modules.transfer.integration;

import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.organization.service.OrganizationApprovalQueryService;
import com.flowora.hr.modules.permission.service.RoleUserResolver;
import com.flowora.hr.modules.process.definition.ApprovalNodeDefinition;
import com.flowora.hr.modules.process.definition.ApproverSource;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.transfer.service.TransferApprovalApplicationService;
import com.flowora.hr.modules.transfer.vo.ApprovalContextVO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TransferDepartmentManagerApprovalActorResolverTests {
    @Test
    void resolvesCurrentAndTargetDepartmentManagersFromPublicContracts() {
        TransferApprovalApplicationService transfers = mock(TransferApprovalApplicationService.class);
        OrganizationApprovalQueryService organizations = mock(OrganizationApprovalQueryService.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        RoleUserResolver roleUsers = mock(RoleUserResolver.class);
        when(transfers.getApprovalContext(20L)).thenReturn(new ApprovalContextVO(
                20L, "TFR-20", "TRANSFER", 100L, 2L, null, 1L, 2L, 9L, 4));
        when(organizations.departmentManager(1L)).thenReturn(
                new OrganizationApprovalQueryService.DepartmentManagerRef(1L, 101L));
        when(organizations.departmentManager(2L)).thenReturn(
                new OrganizationApprovalQueryService.DepartmentManagerRef(2L, 102L));
        when(organizations.departmentManagerHierarchy(2L)).thenReturn(List.of(
                new OrganizationApprovalQueryService.DepartmentManagerRef(2L, 102L)));
        when(identities.findActiveByEmployeeId(101L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(1001L, 101L, "原部门主管")));
        when(identities.findActiveByEmployeeId(102L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(1002L, 102L, "新部门主管")));
        TransferDepartmentManagerApprovalActorResolver resolver =
                new TransferDepartmentManagerApprovalActorResolver(transfers, organizations, identities, roleUsers);
        ProcessInstance instance = new ProcessInstance();
        instance.setBusinessModule("EMP_FLOW");
        instance.setBusinessId(20L);

        assertThat(resolver.resolve(instance, new ApprovalNodeDefinition(
                "CURRENT_MANAGER", "原部门主管审批", ApproverSource.CURRENT_DEPARTMENT_MANAGER)))
                .isEqualTo(new com.flowora.hr.modules.process.port.ApprovalActorResolver.ResolvedApprovalActor(
                        1001L, 101L, "原部门主管"));
        assertThat(resolver.resolve(instance, new ApprovalNodeDefinition(
                "TARGET_MANAGER", "新部门主管审批", ApproverSource.TARGET_DEPARTMENT_MANAGER)))
                .isEqualTo(new com.flowora.hr.modules.process.port.ApprovalActorResolver.ResolvedApprovalActor(
                        1002L, 102L, "新部门主管"));
    }

    @Test
    void onboardingFallsBackToNearestActiveAncestorManager() {
        TransferApprovalApplicationService transfers = mock(TransferApprovalApplicationService.class);
        OrganizationApprovalQueryService organizations = mock(OrganizationApprovalQueryService.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        RoleUserResolver roleUsers = mock(RoleUserResolver.class);
        when(transfers.getApprovalContext(20L)).thenReturn(new ApprovalContextVO(
                20L, "ONB-20", "ONBOARDING", null, 8L, null, null, null, 9L, 4));
        when(organizations.departmentManagerHierarchy(8L)).thenReturn(List.of(
                new OrganizationApprovalQueryService.DepartmentManagerRef(8L, null),
                new OrganizationApprovalQueryService.DepartmentManagerRef(3L, 301L)));
        when(identities.findActiveByEmployeeId(301L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(3001L, 301L, "根部门负责人")));
        ProcessInstance instance = new ProcessInstance();
        instance.setBusinessModule("EMP_FLOW");
        instance.setBusinessId(20L);
        instance.setProcessType("ONBOARD_APPROVAL");

        assertThat(new TransferDepartmentManagerApprovalActorResolver(transfers, organizations, identities, roleUsers)
                .resolve(instance, new ApprovalNodeDefinition("DEPARTMENT_MANAGER", "用人部门主管审批",
                        ApproverSource.TARGET_DEPARTMENT_MANAGER)))
                .isEqualTo(new com.flowora.hr.modules.process.port.ApprovalActorResolver.ResolvedApprovalActor(
                        3001L, 301L, "根部门负责人"));
    }

    @Test
    void onboardingPrefersItsOwnDepartmentManagerOverAncestors() {
        TransferApprovalApplicationService transfers = mock(TransferApprovalApplicationService.class);
        OrganizationApprovalQueryService organizations = mock(OrganizationApprovalQueryService.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        RoleUserResolver roleUsers = mock(RoleUserResolver.class);
        when(transfers.getApprovalContext(20L)).thenReturn(new ApprovalContextVO(
                20L, "ONB-20", "ONBOARDING", null, 8L, null, null, null, 9L, 4));
        when(organizations.departmentManagerHierarchy(8L)).thenReturn(List.of(
                new OrganizationApprovalQueryService.DepartmentManagerRef(8L, 801L),
                new OrganizationApprovalQueryService.DepartmentManagerRef(3L, 301L)));
        when(identities.findActiveByEmployeeId(801L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(8001L, 801L, "目标部门负责人")));
        ProcessInstance instance = new ProcessInstance();
        instance.setBusinessModule("EMP_FLOW");
        instance.setBusinessId(20L);
        instance.setProcessType("ONBOARD_APPROVAL");

        assertThat(new TransferDepartmentManagerApprovalActorResolver(transfers, organizations, identities, roleUsers)
                .resolve(instance, new ApprovalNodeDefinition("DEPARTMENT_MANAGER", "用人部门主管审批",
                        ApproverSource.TARGET_DEPARTMENT_MANAGER)))
                .isEqualTo(new com.flowora.hr.modules.process.port.ApprovalActorResolver.ResolvedApprovalActor(
                        8001L, 801L, "目标部门负责人"));
    }

    @Test
    void transferFallsBackToTheNearestParentDepartmentManager() {
        TransferApprovalApplicationService transfers = mock(TransferApprovalApplicationService.class);
        OrganizationApprovalQueryService organizations = mock(OrganizationApprovalQueryService.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        RoleUserResolver roleUsers = mock(RoleUserResolver.class);
        when(transfers.getApprovalContext(20L)).thenReturn(new ApprovalContextVO(
                20L, "TFR-20", "TRANSFER", 100L, 8L, null, 1L, 8L, 9L, 4));
        when(organizations.departmentManagerHierarchy(8L)).thenReturn(List.of(
                new OrganizationApprovalQueryService.DepartmentManagerRef(8L, null),
                new OrganizationApprovalQueryService.DepartmentManagerRef(3L, 301L)));
        when(identities.findActiveByEmployeeId(301L)).thenReturn(Optional.of(
                new UserIdentityQueryService.UserIdentity(3001L, 301L, "上级部门负责人")));
        ProcessInstance instance = new ProcessInstance();
        instance.setBusinessModule("EMP_FLOW");
        instance.setBusinessId(20L);
        instance.setProcessType("TRANSFER_APPROVAL");

        assertThat(new TransferDepartmentManagerApprovalActorResolver(transfers, organizations, identities, roleUsers)
                .resolve(instance, new ApprovalNodeDefinition("TARGET_MANAGER", "新部门主管审批",
                        ApproverSource.TARGET_DEPARTMENT_MANAGER)))
                .isEqualTo(new com.flowora.hr.modules.process.port.ApprovalActorResolver.ResolvedApprovalActor(
                        3001L, 301L, "上级部门负责人"));
    }

    @Test
    void transferFallsBackToCeoWhenNoDepartmentManagerHasAnActiveAccount() {
        TransferApprovalApplicationService transfers = mock(TransferApprovalApplicationService.class);
        OrganizationApprovalQueryService organizations = mock(OrganizationApprovalQueryService.class);
        UserIdentityQueryService identities = mock(UserIdentityQueryService.class);
        RoleUserResolver roleUsers = mock(RoleUserResolver.class);
        when(transfers.getApprovalContext(20L)).thenReturn(new ApprovalContextVO(
                20L, "TFR-20", "TRANSFER", 100L, 8L, null, 1L, 8L, 9L, 4));
        when(organizations.departmentManagerHierarchy(8L)).thenReturn(List.of(
                new OrganizationApprovalQueryService.DepartmentManagerRef(8L, null)));
        when(roleUsers.resolveUnique(org.mockito.ArgumentMatchers.eq("CEO"),
                org.mockito.ArgumentMatchers.eq("EMP_FLOW"), org.mockito.ArgumentMatchers.isNull(),
                org.mockito.ArgumentMatchers.any(java.time.LocalDateTime.class)))
                .thenReturn(new RoleUserResolver.ResolvedRoleUser(9001L, 901L, "CEO", "ALL", 1));
        ProcessInstance instance = new ProcessInstance();
        instance.setBusinessModule("EMP_FLOW");
        instance.setBusinessId(20L);
        instance.setProcessType("TRANSFER_APPROVAL");

        assertThat(new TransferDepartmentManagerApprovalActorResolver(transfers, organizations, identities, roleUsers)
                .resolve(instance, new ApprovalNodeDefinition("TARGET_MANAGER", "新部门主管审批",
                        ApproverSource.TARGET_DEPARTMENT_MANAGER)))
                .isEqualTo(new com.flowora.hr.modules.process.port.ApprovalActorResolver.ResolvedApprovalActor(
                        9001L, 901L, "CEO", "CEO", "ALL", 1));
    }
}
