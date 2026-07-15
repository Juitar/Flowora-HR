package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.AnnualLeaveGrantResult;
import com.flowora.hr.modules.attendance.entity.LeaveBalance;
import com.flowora.hr.modules.attendance.entity.LeaveBalanceDetail;
import com.flowora.hr.modules.attendance.mapper.LeaveBalanceDetailMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveBalanceMapper;
import com.flowora.hr.modules.attendance.service.LeaveBalancePolicy;
import com.flowora.hr.modules.attendance.service.LeaveBalanceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Service
public class LeaveBalanceServiceImpl implements LeaveBalanceService {
    private final LeaveBalanceMapper balanceMapper;
    private final LeaveBalanceDetailMapper detailMapper;
    private final LeaveBalancePolicy policy;

    public LeaveBalanceServiceImpl(LeaveBalanceMapper balanceMapper, LeaveBalanceDetailMapper detailMapper,
                                   LeaveBalancePolicy policy) {
        this.balanceMapper = balanceMapper;
        this.detailMapper = detailMapper;
        this.policy = policy;
    }

    @Override
    @Transactional
    public void freeze(Long employeeId, String leaveType, int year, BigDecimal hours) {
        policy.validateBalanceDeduction(hours);
        LeaveBalance balance = requireBalance(employeeId, leaveType, year);
        if (balance.getRemainingHours().compareTo(hours) < 0) {
            throw new BusinessException(2_07_006, "假期余额不足");
        }
        if ("COMP_TIME".equals(leaveType)) {
            freezeCompTimeDetails(employeeId, year, hours);
        }
        balance.setFrozenHours(balance.getFrozenHours().add(hours));
        balance.setRemainingHours(balance.getRemainingHours().subtract(hours));
        updateBalance(balance);
    }

    @Override
    @Transactional
    public void approveFrozen(Long employeeId, String leaveType, int year, BigDecimal hours) {
        policy.validateBalanceDeduction(hours);
        LeaveBalance balance = requireBalance(employeeId, leaveType, year);
        if (balance.getFrozenHours().compareTo(hours) < 0) {
            throw new BusinessException(2_07_006, "冻结假期余额不足");
        }
        balance.setFrozenHours(balance.getFrozenHours().subtract(hours));
        balance.setUsedHours(balance.getUsedHours().add(hours));
        if ("COMP_TIME".equals(leaveType)) {
            approveFrozenCompTimeDetails(employeeId, year, hours);
        }
        updateBalance(balance);
    }

    @Override
    @Transactional
    public void releaseFrozen(Long employeeId, String leaveType, int year, BigDecimal hours) {
        policy.validateBalanceDeduction(hours);
        LeaveBalance balance = requireBalance(employeeId, leaveType, year);
        if (balance.getFrozenHours().compareTo(hours) < 0) {
            throw new BusinessException(2_07_006, "冻结假期余额不足");
        }
        balance.setFrozenHours(balance.getFrozenHours().subtract(hours));
        BigDecimal released = "COMP_TIME".equals(leaveType)
                ? releaseFrozenCompTimeDetails(employeeId, year, hours, LocalDateTime.now()) : hours;
        balance.setRemainingHours(balance.getRemainingHours().add(released));
        updateBalance(balance);
    }

    @Override
    @Transactional
    public void grantCompTime(Long employeeId, Long overtimeRequestId, BigDecimal hours, YearMonth overtimeMonth) {
        policy.validateBalanceDeduction(hours);
        if (detailMapper.selectCount(new LambdaQueryWrapper<LeaveBalanceDetail>()
                .eq(LeaveBalanceDetail::getEmployeeId, employeeId)
                .eq(LeaveBalanceDetail::getLeaveType, "COMP_TIME")
                .eq(LeaveBalanceDetail::getBalanceYear, overtimeMonth.getYear())
                .eq(LeaveBalanceDetail::getSourceType, "OVERTIME")
                .eq(LeaveBalanceDetail::getSourceId, overtimeRequestId)) > 0) {
            return;
        }
        LeaveBalanceDetail detail = new LeaveBalanceDetail();
        detail.setEmployeeId(employeeId);
        detail.setLeaveType("COMP_TIME");
        detail.setBalanceYear(overtimeMonth.getYear());
        detail.setSourceType("OVERTIME");
        detail.setSourceId(overtimeRequestId);
        detail.setGrantHours(hours);
        detail.setUsedHours(BigDecimal.ZERO);
        detail.setFrozenHours(BigDecimal.ZERO);
        detail.setRemainingHours(hours);
        detail.setExpireTime(policy.compTimeExpireTime(overtimeMonth));
        detail.setStatus("VALID");
        detail.setCreateTime(LocalDateTime.now());
        detailMapper.insert(detail);
        LeaveBalance balance = findBalance(employeeId, "COMP_TIME", overtimeMonth.getYear());
        if (balance == null) {
            balance = new LeaveBalance();
            balance.setEmployeeId(employeeId);
            balance.setLeaveType("COMP_TIME");
            balance.setYear(overtimeMonth.getYear());
            balance.setTotalHours(hours);
            balance.setUsedHours(BigDecimal.ZERO);
            balance.setFrozenHours(BigDecimal.ZERO);
            balance.setRemainingHours(hours);
            balance.setVersion(0);
            balance.setUpdateTime(LocalDateTime.now());
            balanceMapper.insert(balance);
        } else {
            balance.setTotalHours(balance.getTotalHours().add(hours));
            balance.setRemainingHours(balance.getRemainingHours().add(hours));
            updateBalance(balance);
        }
    }

    @Override
    @Transactional
    public AnnualLeaveGrantResult grantAnnual(Long employeeId, Long sourceId, int year, int tenureYears,
                                              int activeMonthsInYear) {
        if (employeeId == null || sourceId == null) {
            throw new BusinessException(2_07_006, "年假初始化来源不完整");
        }
        BigDecimal hours = policy.calculateAnnualHours(tenureYears, activeMonthsInYear);
        LeaveBalanceDetail existing = detailMapper.selectOne(new LambdaQueryWrapper<LeaveBalanceDetail>()
                .eq(LeaveBalanceDetail::getEmployeeId, employeeId)
                .eq(LeaveBalanceDetail::getLeaveType, "ANNUAL")
                .eq(LeaveBalanceDetail::getBalanceYear, year)
                .eq(LeaveBalanceDetail::getSourceType, "ANNUAL_INIT")
                .eq(LeaveBalanceDetail::getSourceId, sourceId));
        if (existing != null) {
            LeaveBalance balance = requireBalance(employeeId, "ANNUAL", year);
            BigDecimal delta = hours.subtract(existing.getGrantHours());
            balance.setTotalHours(balance.getTotalHours().add(delta));
            balance.setRemainingHours(balance.getRemainingHours().add(delta));
            updateBalance(balance);
            existing.setGrantHours(hours);
            existing.setUsedHours(balance.getUsedHours());
            existing.setFrozenHours(balance.getFrozenHours());
            existing.setRemainingHours(balance.getRemainingHours());
            existing.setStatus(balance.getRemainingHours().signum() > 0 ? "VALID" : "USED_UP");
            detailMapper.updateById(existing);
            return annualGrantResult(hours, balance.getRemainingHours());
        }
        LeaveBalanceDetail detail = new LeaveBalanceDetail();
        detail.setEmployeeId(employeeId);
        detail.setLeaveType("ANNUAL");
        detail.setBalanceYear(year);
        detail.setSourceType("ANNUAL_INIT");
        detail.setSourceId(sourceId);
        detail.setGrantHours(hours);
        detail.setUsedHours(BigDecimal.ZERO.setScale(2));
        detail.setFrozenHours(BigDecimal.ZERO.setScale(2));
        detail.setRemainingHours(hours);
        detail.setStatus(hours.signum() == 0 ? "USED_UP" : "VALID");
        detail.setCreateTime(LocalDateTime.now());
        detailMapper.insert(detail);
        LeaveBalance balance = findBalance(employeeId, "ANNUAL", year);
        if (balance == null) {
            balance = new LeaveBalance();
            balance.setEmployeeId(employeeId);
            balance.setLeaveType("ANNUAL");
            balance.setYear(year);
            balance.setTotalHours(hours);
            balance.setUsedHours(BigDecimal.ZERO.setScale(2));
            balance.setFrozenHours(BigDecimal.ZERO.setScale(2));
            balance.setRemainingHours(hours);
            balance.setVersion(0);
            balance.setUpdateTime(LocalDateTime.now());
            balanceMapper.insert(balance);
        } else {
            balance.setTotalHours(balance.getTotalHours().add(hours));
            balance.setRemainingHours(balance.getRemainingHours().add(hours));
            updateBalance(balance);
        }
        return annualGrantResult(hours, balance.getRemainingHours());
    }

    private AnnualLeaveGrantResult annualGrantResult(BigDecimal entitlementHours, BigDecimal remainingHours) {
        BigDecimal normalizedRemaining = value(remainingHours).setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal overdrawHours = normalizedRemaining.signum() < 0
                ? normalizedRemaining.negate() : BigDecimal.ZERO.setScale(2);
        return new AnnualLeaveGrantResult(entitlementHours, normalizedRemaining, overdrawHours);
    }

    private void freezeCompTimeDetails(Long employeeId, int year, BigDecimal hours) {
        List<LeaveBalanceDetail> details = detailMapper.selectList(new LambdaQueryWrapper<LeaveBalanceDetail>()
                .eq(LeaveBalanceDetail::getEmployeeId, employeeId)
                .eq(LeaveBalanceDetail::getLeaveType, "COMP_TIME")
                .eq(LeaveBalanceDetail::getBalanceYear, year)
                .eq(LeaveBalanceDetail::getStatus, "VALID")
                .gt(LeaveBalanceDetail::getRemainingHours, BigDecimal.ZERO)
                .orderByAsc(LeaveBalanceDetail::getExpireTime, LeaveBalanceDetail::getId));
        BigDecimal pending = hours;
        for (LeaveBalanceDetail detail : details) {
            if (pending.signum() == 0) break;
            BigDecimal frozen = detail.getRemainingHours().min(pending);
            detail.setFrozenHours(value(detail.getFrozenHours()).add(frozen));
            detail.setRemainingHours(detail.getRemainingHours().subtract(frozen));
            detailMapper.updateById(detail);
            pending = pending.subtract(frozen);
        }
        if (pending.signum() > 0) {
            throw new BusinessException(2_07_006, "调休余额明细不足");
        }
    }

    private void approveFrozenCompTimeDetails(Long employeeId, int year, BigDecimal hours) {
        List<LeaveBalanceDetail> details = frozenCompTimeDetails(employeeId, year);
        BigDecimal pending = hours;
        for (LeaveBalanceDetail detail : details) {
            if (pending.signum() == 0) break;
            BigDecimal approved = value(detail.getFrozenHours()).min(pending);
            detail.setFrozenHours(value(detail.getFrozenHours()).subtract(approved));
            detail.setUsedHours(value(detail.getUsedHours()).add(approved));
            if (detail.getRemainingHours().signum() == 0 && detail.getFrozenHours().signum() == 0) {
                detail.setStatus("USED_UP");
            }
            detailMapper.updateById(detail);
            pending = pending.subtract(approved);
        }
        if (pending.signum() > 0) {
            throw new BusinessException(2_07_006, "冻结调休余额明细不足");
        }
    }

    private BigDecimal releaseFrozenCompTimeDetails(Long employeeId, int year, BigDecimal hours,
                                                     LocalDateTime now) {
        List<LeaveBalanceDetail> details = frozenCompTimeDetails(employeeId, year);
        BigDecimal pending = hours;
        BigDecimal released = BigDecimal.ZERO.setScale(2);
        for (LeaveBalanceDetail detail : details) {
            if (pending.signum() == 0) break;
            BigDecimal amount = value(detail.getFrozenHours()).min(pending);
            detail.setFrozenHours(value(detail.getFrozenHours()).subtract(amount));
            boolean expired = detail.getExpireTime() != null && !detail.getExpireTime().isAfter(now);
            if (expired) {
                if (detail.getRemainingHours().signum() == 0 && detail.getFrozenHours().signum() == 0) {
                    detail.setStatus("EXPIRED");
                }
            } else {
                detail.setRemainingHours(detail.getRemainingHours().add(amount));
                released = released.add(amount);
            }
            detailMapper.updateById(detail);
            pending = pending.subtract(amount);
        }
        if (pending.signum() > 0) {
            throw new BusinessException(2_07_006, "冻结调休余额明细不足");
        }
        return released;
    }

    private List<LeaveBalanceDetail> frozenCompTimeDetails(Long employeeId, int year) {
        return detailMapper.selectList(new LambdaQueryWrapper<LeaveBalanceDetail>()
                .eq(LeaveBalanceDetail::getEmployeeId, employeeId)
                .eq(LeaveBalanceDetail::getLeaveType, "COMP_TIME")
                .eq(LeaveBalanceDetail::getBalanceYear, year)
                .eq(LeaveBalanceDetail::getStatus, "VALID")
                .gt(LeaveBalanceDetail::getFrozenHours, BigDecimal.ZERO)
                .orderByAsc(LeaveBalanceDetail::getExpireTime, LeaveBalanceDetail::getId));
    }

    private BigDecimal value(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO.setScale(2) : amount;
    }

    private LeaveBalance requireBalance(Long employeeId, String leaveType, int year) {
        LeaveBalance balance = findBalance(employeeId, leaveType, year);
        if (balance == null) throw new BusinessException(2_07_006, "假期余额不存在");
        return balance;
    }

    private LeaveBalance findBalance(Long employeeId, String leaveType, int year) {
        return balanceMapper.selectOne(new LambdaQueryWrapper<LeaveBalance>()
                .eq(LeaveBalance::getEmployeeId, employeeId)
                .eq(LeaveBalance::getLeaveType, leaveType)
                .eq(LeaveBalance::getYear, year));
    }

    private void updateBalance(LeaveBalance balance) {
        balance.setUpdateTime(LocalDateTime.now());
        if (balanceMapper.updateById(balance) != 1) {
            throw new BusinessException(2_07_006, "假期余额版本冲突，请重试");
        }
    }
}
