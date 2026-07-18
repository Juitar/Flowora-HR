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
        var requester = employees.lifecycleSnapshot(current);
        var target = employees.lifecycleSnapshot(targetEmployeeId);
        if (Objects.equals(requester.directReportId(), target.directReportId())) {
            throw forbidden("不能对同级员工发起非自愿离职");
        }
        Set<Long> visited = new HashSet<>();
        Long superior = requester.directReportId();
        while (current != null) {
            if (!visited.add(current)) throw forbidden("组织汇报关系存在循环，不能发起非自愿离职");
            if (Objects.equals(superior, targetEmployeeId)) throw forbidden("不能对本人直属或上级发起非自愿离职");
            current = superior;
            if (current != null) superior = employees.lifecycleSnapshot(current).directReportId();
        }
    }

    private BusinessException forbidden(String message) {
        return new BusinessException(TransferErrorCode.SCOPE_FORBIDDEN, message);
    }
}
