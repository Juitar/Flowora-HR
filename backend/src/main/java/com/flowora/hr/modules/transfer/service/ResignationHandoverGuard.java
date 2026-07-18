package com.flowora.hr.modules.transfer.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.transfer.constant.TransferErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
@RequiredArgsConstructor
public class ResignationHandoverGuard {
    private final EmployeeQueryService employees;

    public void assertEligible(Long employeeId, Long handoverPersonId) {
        var employee = employees.lifecycleSnapshot(employeeId);
        var handover = employees.lifecycleSnapshot(handoverPersonId);
        if (Objects.equals(employeeId, handoverPersonId)
                || (handover.status() != 1 && handover.status() != 2)
                || !Objects.equals(employee.departmentId(), handover.departmentId())) {
            throw new BusinessException(TransferErrorCode.HANDOVER_INVALID, "交接人必须是该员工所在部门的在职员工");
        }
    }
}
