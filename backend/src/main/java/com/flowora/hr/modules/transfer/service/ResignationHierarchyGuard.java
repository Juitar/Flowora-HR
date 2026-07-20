package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import com.flowora.hr.modules.transfer.integration.TransferActorProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class ResignationHierarchyGuard {
    private final EmployeeQueryService employees;
    private final TransferActorProvider actor;

    public void assertAllowed(Long targetEmployeeId, String resignReason) {
        if (!"INVOLUNTARY".equalsIgnoreCase(resignReason)) return;
        Long current = actor.employeeId();
        if (current == null) throw forbidden("无法确认发起人的员工归属，不能发起非自愿离职");
        if (Objects.equals(current, targetEmployeeId)) throw forbidden("不能对本人发起非自愿离职");
        Set<Long> visited = new HashSet<>();
        while (current != null) {
            if (!visited.add(current)) throw forbidden("组织汇报关系存在循环，不能发起非自愿离职");
            var snapshot = employees.lifecycleSnapshot(current);
            if (snapshot == null) throw forbidden("无法读取发起人的汇报关系，不能发起非自愿离职");
            Long superior = snapshot.directReportId();
            if (Objects.equals(superior, targetEmployeeId)) throw forbidden("不能对本人上级发起非自愿离职");
            current = superior;
        }
    }

    /** Shared by the candidate lookup and the create-time protection. */
    public Set<Long> involuntaryForbiddenEmployeeIds() {
        Long current = actor.employeeId();
        if (current == null) throw forbidden("无法确认发起人的员工归属，不能发起非自愿离职");
        Set<Long> visited = new HashSet<>();
        Set<Long> forbidden = new HashSet<>();
        while (current != null) {
            if (!visited.add(current)) throw forbidden("组织汇报关系存在循环，不能发起非自愿离职");
            forbidden.add(current);
            var snapshot = employees.lifecycleSnapshot(current);
            if (snapshot == null) throw forbidden("无法读取发起人的汇报关系，不能发起非自愿离职");
            current = snapshot.directReportId();
        }
        return Set.copyOf(forbidden);
    }

    private BusinessException forbidden(String message) {
        return new BusinessException(TransferErrorCode.SCOPE_FORBIDDEN, message);
    }
}
