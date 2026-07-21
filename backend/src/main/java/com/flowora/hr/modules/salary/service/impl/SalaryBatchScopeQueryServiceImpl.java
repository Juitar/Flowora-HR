package com.flowora.hr.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.salary.entity.SalaryBatchMember;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMemberMapper;
import com.flowora.hr.modules.salary.service.SalaryBatchScopeQueryService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SalaryBatchScopeQueryServiceImpl implements SalaryBatchScopeQueryService {
    private final SalaryBatchMapper batches;
    private final SalaryBatchMemberMapper members;

    public SalaryBatchScopeQueryServiceImpl(SalaryBatchMapper batches, SalaryBatchMemberMapper members) {
        this.batches = batches;
        this.members = members;
    }

    @Override
    public List<Long> employeeIds(Long batchId) {
        if (batchId == null || batchId <= 0 || batches.selectById(batchId) == null) return List.of();
        return members.selectList(new LambdaQueryWrapper<SalaryBatchMember>()
                        .select(SalaryBatchMember::getEmployeeId)
                        .eq(SalaryBatchMember::getBatchId, batchId)
                        .orderByAsc(SalaryBatchMember::getEmployeeId))
                .stream().map(SalaryBatchMember::getEmployeeId).distinct().toList();
    }
}
