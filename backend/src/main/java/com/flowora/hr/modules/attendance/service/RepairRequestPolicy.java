package com.flowora.hr.modules.attendance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.RepairRequest;
import com.flowora.hr.modules.attendance.mapper.RepairRequestMapper;
import org.springframework.stereotype.Component;

@Component
public class RepairRequestPolicy {
    private static final long MAX_REQUESTS_PER_MONTH = 2;
    private final RepairRequestMapper repairRequestMapper;

    public RepairRequestPolicy(RepairRequestMapper repairRequestMapper) {
        this.repairRequestMapper = repairRequestMapper;
    }

    public void validateCanSubmit(Long employeeId, String repairMonth) {
        long submitted = repairRequestMapper.selectCount(new LambdaQueryWrapper<RepairRequest>()
                .eq(RepairRequest::getEmployeeId, employeeId)
                .eq(RepairRequest::getRepairMonth, repairMonth)
                .ne(RepairRequest::getApprovalStatus, "CANCELED"));
        if (submitted >= MAX_REQUESTS_PER_MONTH) {
            throw new BusinessException(2_07_005, "同一自然月最多提交 2 次补卡申请");
        }
    }
}
