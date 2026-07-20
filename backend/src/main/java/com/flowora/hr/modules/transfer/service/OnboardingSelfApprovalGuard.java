package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.service.UserIdentityQueryService;
import com.flowora.hr.modules.organization.service.OrganizationApprovalQueryService;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Gives onboarding applicants an actionable explanation before the approval
 * center rejects a department-manager self-review.
 */
@Component
@RequiredArgsConstructor
public class OnboardingSelfApprovalGuard {
    private static final String MESSAGE = "当前用人部门主管与入职申请发起人相同。审批中心禁止申请人自审，请由其他具备入职发起权限的 HR 发起，或调整该部门负责人后再提交。";

    private final OrganizationApprovalQueryService organizations;
    private final UserIdentityQueryService identities;

    public void assertApplicantIsNotTargetDepartmentManager(Long departmentId, Long applicantUserId) {
        if (departmentId == null || applicantUserId == null) {
            return;
        }
        List<OrganizationApprovalQueryService.DepartmentManagerRef> hierarchy = Optional
                .ofNullable(organizations.departmentManagerHierarchy(departmentId))
                .orElseGet(List::of);
        boolean applicantIsApprover = hierarchy.stream()
                .map(OrganizationApprovalQueryService.DepartmentManagerRef::managerEmployeeId)
                .filter(Objects::nonNull)
                .map(identities::findActiveByEmployeeId)
                .flatMap(Optional::stream)
                .findFirst()
                .map(identity -> Objects.equals(identity.userId(), applicantUserId))
                .orElse(false);
        if (applicantIsApprover) {
            throw new BusinessException(TransferErrorCode.STATE_INVALID, MESSAGE);
        }
    }
}
