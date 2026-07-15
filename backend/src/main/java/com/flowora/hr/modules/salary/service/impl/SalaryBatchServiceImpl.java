package com.flowora.hr.modules.salary.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.dto.CreateSalaryBatchCommand;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryBatchMember;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMemberMapper;
import com.flowora.hr.modules.salary.service.SalaryBatchService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class SalaryBatchServiceImpl implements SalaryBatchService {
    private final SalaryBatchMapper batchMapper;
    private final SalaryBatchMemberMapper memberMapper;

    public SalaryBatchServiceImpl(SalaryBatchMapper batchMapper, SalaryBatchMemberMapper memberMapper) {
        this.batchMapper = batchMapper;
        this.memberMapper = memberMapper;
    }

    @Override
    @Transactional
    public SalaryBatch create(CreateSalaryBatchCommand command) {
        validate(command);
        SalaryBatch existing = findByRequestId(command.requestId());
        if (existing != null) return requireSameRequest(existing, command);
        SalaryBatch batch = new SalaryBatch();
        batch.setSalaryMonth(command.salaryMonth());
        batch.setBatchName(command.batchName());
        batch.setBusinessCode(command.businessCode());
        batch.setRequestId(command.requestId());
        batch.setEmployeeScope(command.employeeScope());
        batch.setCreatorId(command.creatorId());
        batch.setStatus("DRAFT");
        batch.setTotalGrossSalary(BigDecimal.ZERO);
        batch.setTotalDeduction(BigDecimal.ZERO);
        batch.setTotalTax(BigDecimal.ZERO);
        batch.setTotalNetSalary(BigDecimal.ZERO);
        batch.setRetryCount(0);
        batch.setSubmitRound(0);
        batch.setVersion(0);
        try {
            batchMapper.insert(batch);
            for (Long employeeId : command.employeeIds()) {
                SalaryBatchMember member = new SalaryBatchMember();
                member.setBatchId(batch.getId());
                member.setEmployeeId(employeeId);
                member.setCreateTime(LocalDateTime.now());
                memberMapper.insert(member);
            }
        } catch (DuplicateKeyException exception) {
            existing = findByRequestId(command.requestId());
            if (existing != null) return requireSameRequest(existing, command);
            throw new BusinessException(2_08_001, "薪资月份、批次名称或业务编号重复");
        }
        return batch;
    }

    private void validate(CreateSalaryBatchCommand command) {
        if (command == null || isBlank(command.batchName()) || command.batchName().length() > 100
                || isBlank(command.businessCode()) || command.businessCode().length() > 64
                || isBlank(command.employeeScope()) || command.employeeScope().length() > 500
                || command.creatorId() == null || command.employeeIds() == null || command.employeeIds().isEmpty()
                || command.employeeIds().stream().anyMatch(id -> id == null || id <= 0)
                || isBlank(command.requestId()) || command.requestId().length() > 64
                || !command.requestId().equals(command.requestId().trim())) {
            throw new BusinessException(2_08_001, "薪资批次创建参数不完整");
        }
        try {
            YearMonth.parse(command.salaryMonth());
        } catch (DateTimeParseException | NullPointerException exception) {
            throw new BusinessException(2_08_001, "薪资月份格式不合法");
        }
        List<Long> employeeIds = command.employeeIds();
        if (new HashSet<>(employeeIds).size() != employeeIds.size()) {
            throw new BusinessException(2_08_001, "薪资批次员工范围不能重复");
        }
    }

    private SalaryBatch findByRequestId(String requestId) {
        if (isBlank(requestId)) return null;
        return batchMapper.selectOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SalaryBatch>()
                .eq(SalaryBatch::getRequestId, requestId));
    }

    private SalaryBatch requireSameRequest(SalaryBatch existing, CreateSalaryBatchCommand command) {
        List<SalaryBatchMember> members = memberMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SalaryBatchMember>()
                        .eq(SalaryBatchMember::getBatchId, existing.getId()));
        Set<Long> existingEmployeeIds = members.stream().map(SalaryBatchMember::getEmployeeId)
                .collect(java.util.stream.Collectors.toSet());
        boolean same = java.util.Objects.equals(existing.getSalaryMonth(), command.salaryMonth())
                && java.util.Objects.equals(existing.getBatchName(), command.batchName())
                && java.util.Objects.equals(existing.getBusinessCode(), command.businessCode())
                && java.util.Objects.equals(existing.getEmployeeScope(), command.employeeScope())
                && java.util.Objects.equals(existing.getCreatorId(), command.creatorId())
                && existingEmployeeIds.equals(new HashSet<>(command.employeeIds()));
        if (!same) throw new BusinessException(2_08_001, "requestId 已被其他薪资批次创建请求使用");
        return existing;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
