package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.LeaveBalance;
import com.flowora.hr.modules.attendance.entity.LeaveBalanceDetail;
import com.flowora.hr.modules.attendance.mapper.LeaveBalanceDetailMapper;
import com.flowora.hr.modules.attendance.mapper.LeaveBalanceMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@ConditionalOnProperty(name = "flowora.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class LeaveBalanceExpirationService {
    private final LeaveBalanceDetailMapper detailMapper;
    private final LeaveBalanceMapper balanceMapper;

    public LeaveBalanceExpirationService(LeaveBalanceDetailMapper detailMapper, LeaveBalanceMapper balanceMapper) {
        this.detailMapper = detailMapper;
        this.balanceMapper = balanceMapper;
    }

    @Scheduled(cron = "${flowora.attendance.leave-expire-cron:0 0 2 * * *}",
            zone = "${flowora.scheduling.zone:Asia/Shanghai}")
    @Transactional
    public void expireDue() {
        expireDue(LocalDateTime.now());
    }

    @Transactional
    public int expireDue(LocalDateTime now) {
        int count = 0;
        for (LeaveBalanceDetail detail : detailMapper.selectList(new LambdaQueryWrapper<LeaveBalanceDetail>()
                .eq(LeaveBalanceDetail::getLeaveType, "COMP_TIME")
                .eq(LeaveBalanceDetail::getStatus, "VALID")
                .le(LeaveBalanceDetail::getExpireTime, now)
                .gt(LeaveBalanceDetail::getRemainingHours, BigDecimal.ZERO)
                .orderByAsc(LeaveBalanceDetail::getExpireTime, LeaveBalanceDetail::getId))) {
            BigDecimal expiredHours = detail.getRemainingHours();
            LeaveBalance balance = balanceMapper.selectOne(new LambdaQueryWrapper<LeaveBalance>()
                    .eq(LeaveBalance::getEmployeeId, detail.getEmployeeId())
                    .eq(LeaveBalance::getLeaveType, "COMP_TIME")
                    .eq(LeaveBalance::getYear, detail.getBalanceYear()));
            if (balance == null || balance.getRemainingHours().compareTo(expiredHours) < 0) {
                throw new BusinessException(2_07_006, "调休汇总余额与明细不一致，不能执行过期");
            }
            detail.setRemainingHours(BigDecimal.ZERO.setScale(2));
            detail.setStatus(value(detail.getFrozenHours()).signum() > 0 ? "VALID" : "EXPIRED");
            detailMapper.updateById(detail);
            balance.setRemainingHours(balance.getRemainingHours().subtract(expiredHours));
            balance.setUpdateTime(now);
            if (balanceMapper.updateById(balance) != 1) {
                throw new BusinessException(2_07_006, "调休余额过期时发生版本冲突");
            }
            count++;
        }
        return count;
    }

    private BigDecimal value(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO.setScale(2) : amount;
    }
}
