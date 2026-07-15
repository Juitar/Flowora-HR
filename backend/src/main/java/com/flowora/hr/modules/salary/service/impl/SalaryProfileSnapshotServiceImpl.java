package com.flowora.hr.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.entity.SalaryProfileSnapshot;
import com.flowora.hr.modules.salary.integration.EmployeeSalaryProfileSource;
import com.flowora.hr.modules.salary.mapper.SalaryProfileSnapshotMapper;
import com.flowora.hr.modules.salary.service.SalaryProfileSnapshotService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

@Service
public class SalaryProfileSnapshotServiceImpl implements SalaryProfileSnapshotService {
    private static final BigDecimal MIN_PROBATION_RATIO = new BigDecimal("0.80");
    private static final BigDecimal MAX_RATIO = BigDecimal.ONE;

    private final SalaryProfileSnapshotMapper snapshotMapper;

    public SalaryProfileSnapshotServiceImpl(SalaryProfileSnapshotMapper snapshotMapper) {
        this.snapshotMapper = snapshotMapper;
    }

    @Override
    public List<SalaryProfileSnapshot> build(Long batchId, List<Long> employeeIds, YearMonth salaryMonth,
                                             List<EmployeeSalaryProfileSource> sources) {
        if (batchId == null || salaryMonth == null || employeeIds == null || employeeIds.isEmpty()) {
            throw business("薪资档案快照参数不完整");
        }
        Map<Long, EmployeeSalaryProfileSource> byEmployee = indexSources(sources, new HashSet<>(employeeIds));
        List<SalaryProfileSnapshot> snapshots = employeeIds.stream()
                .distinct()
                .map(employeeId -> toSnapshot(batchId, employeeId, salaryMonth, byEmployee.get(employeeId)))
                .toList();
        if (snapshots.size() != employeeIds.size()) {
            throw business("薪资批次员工范围包含重复员工");
        }

        return snapshots;
    }

    @Override
    @Transactional
    public List<SalaryProfileSnapshot> replace(Long batchId, List<Long> employeeIds, YearMonth salaryMonth,
                                               List<EmployeeSalaryProfileSource> sources) {
        List<SalaryProfileSnapshot> snapshots = build(batchId, employeeIds, salaryMonth, sources);
        snapshotMapper.delete(new LambdaQueryWrapper<SalaryProfileSnapshot>()
                .eq(SalaryProfileSnapshot::getBatchId, batchId));
        snapshots.forEach(snapshotMapper::insert);
        return snapshots;
    }

    private Map<Long, EmployeeSalaryProfileSource> indexSources(
            List<EmployeeSalaryProfileSource> sources, Set<Long> requestedEmployees) {
        Map<Long, EmployeeSalaryProfileSource> result = new HashMap<>();
        for (EmployeeSalaryProfileSource source : sources == null ? List.<EmployeeSalaryProfileSource>of() : sources) {
            if (source == null || source.employeeId() == null
                    || !requestedEmployees.contains(source.employeeId())
                    || result.putIfAbsent(source.employeeId(), source) != null) {
                throw business("员工薪资档案查询结果重复或缺少员工标识");
            }
        }
        return result;
    }

    private SalaryProfileSnapshot toSnapshot(Long batchId, Long employeeId, YearMonth salaryMonth,
                                             EmployeeSalaryProfileSource source) {
        if (source == null || !source.found()) {
            throw business("员工缺少当期有效薪资档案");
        }
        if (source.accountId() == null || source.baseSalary() == null || source.positionAllowance() == null
                || source.performanceBase() == null || source.probationRatio() == null
                || source.socialSecurityBase() == null || source.socialSecurityRate() == null
                || source.housingFundBase() == null || source.housingFundRate() == null
                || source.effectiveStartDate() == null) {
            throw business("员工薪资档案必要取值不完整");
        }
        if (isNegative(source.baseSalary()) || isNegative(source.positionAllowance())
                || isNegative(source.performanceBase()) || isNegative(source.socialSecurityBase())
                || isNegative(source.housingFundBase()) || isOutsideUnit(source.socialSecurityRate())
                || isOutsideUnit(source.housingFundRate())
                || source.probationRatio().compareTo(MIN_PROBATION_RATIO) < 0
                || source.probationRatio().compareTo(MAX_RATIO) > 0) {
            throw business("员工薪资档案取值超出有效范围");
        }
        if (source.effectiveStartDate().isAfter(salaryMonth.atEndOfMonth())
                || source.effectiveEndDate() != null
                && source.effectiveEndDate().isBefore(salaryMonth.atDay(1))) {
            throw business("员工薪资档案在薪资月份内无效");
        }

        SalaryProfileSnapshot snapshot = new SalaryProfileSnapshot();
        snapshot.setBatchId(batchId);
        snapshot.setEmployeeId(employeeId);
        snapshot.setAccountId(source.accountId());
        snapshot.setBaseSalary(source.baseSalary());
        snapshot.setPositionAllowance(source.positionAllowance());
        snapshot.setPerformanceBase(source.performanceBase());
        snapshot.setProbationRatio(source.probationRatio());
        snapshot.setSocialSecurityBase(source.socialSecurityBase());
        snapshot.setSocialSecurityRate(source.socialSecurityRate());
        snapshot.setHousingFundBase(source.housingFundBase());
        snapshot.setHousingFundRate(source.housingFundRate());
        snapshot.setEffectiveStartDate(source.effectiveStartDate());
        snapshot.setEffectiveEndDate(source.effectiveEndDate());
        snapshot.setCreateTime(LocalDateTime.now());
        return snapshot;
    }

    private boolean isNegative(BigDecimal value) {
        return value.compareTo(BigDecimal.ZERO) < 0;
    }

    private boolean isOutsideUnit(BigDecimal value) {
        return value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(BigDecimal.ONE) > 0;
    }

    private BusinessException business(String message) {
        return new BusinessException(2_08_001, message);
    }
}
