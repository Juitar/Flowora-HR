package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.AnnualLeaveLifecycleCommand;
import com.flowora.hr.modules.attendance.dto.AnnualLeaveLifecycleResult;
import com.flowora.hr.modules.attendance.dto.AnnualLeaveGrantResult;
import com.flowora.hr.modules.attendance.entity.AnnualLeaveLifecycleConsumption;
import com.flowora.hr.modules.attendance.mapper.AnnualLeaveLifecycleConsumptionMapper;
import com.flowora.hr.modules.attendance.service.AttendanceAnnualLeaveApplicationService;
import com.flowora.hr.modules.attendance.service.LeaveBalanceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Set;

@Service
public class AttendanceAnnualLeaveApplicationServiceImpl implements AttendanceAnnualLeaveApplicationService {
    private static final Set<String> EVENT_TYPES = Set.of(
            "ONBOARDING_EFFECTIVE", "YEAR_FIRST_EFFECTIVE", "DEPARTURE_EFFECTIVE");

    private final AnnualLeaveLifecycleConsumptionMapper consumptionMapper;
    private final LeaveBalanceService leaveBalanceService;

    public AttendanceAnnualLeaveApplicationServiceImpl(AnnualLeaveLifecycleConsumptionMapper consumptionMapper,
                                                       LeaveBalanceService leaveBalanceService) {
        this.consumptionMapper = consumptionMapper;
        this.leaveBalanceService = leaveBalanceService;
    }

    @Override
    @Transactional
    public AnnualLeaveLifecycleResult applyLifecycleEvent(AnnualLeaveLifecycleCommand command) {
        validate(command);
        AnnualLeaveLifecycleConsumption existing = find(command.eventId());
        if (existing != null) return duplicate(existing, command);

        int year = command.effectiveDate().getYear();
        int tenureYears = Period.between(command.hireDate(), command.effectiveDate()).getYears();
        int activeMonths = activeMonths(command);
        AnnualLeaveGrantResult grant = leaveBalanceService.grantAnnual(command.employeeId(), command.employeeId(), year,
                tenureYears, activeMonths);
        boolean manualAdjustmentRequired = "DEPARTURE_EFFECTIVE".equals(command.eventType())
                && grant.overdrawHours().signum() > 0;

        AnnualLeaveLifecycleConsumption consumption = new AnnualLeaveLifecycleConsumption();
        consumption.setEventId(command.eventId());
        consumption.setEventType(command.eventType());
        consumption.setEmployeeId(command.employeeId());
        consumption.setHireDate(command.hireDate());
        consumption.setEffectiveDate(command.effectiveDate());
        consumption.setBalanceYear(year);
        consumption.setEntitlementHours(grant.entitlementHours());
        consumption.setRemainingHours(grant.remainingHours());
        consumption.setOverdrawHours(grant.overdrawHours());
        consumption.setManualSalaryAdjustmentRequired(manualAdjustmentRequired);
        consumption.setProcessedTime(java.time.LocalDateTime.now());
        consumptionMapper.insert(consumption);
        return new AnnualLeaveLifecycleResult(command.employeeId(), year, grant.entitlementHours(),
                grant.remainingHours(), grant.overdrawHours(), manualAdjustmentRequired, false);
    }

    private int activeMonths(AnnualLeaveLifecycleCommand command) {
        int year = command.effectiveDate().getYear();
        LocalDate start = command.hireDate().isAfter(LocalDate.of(year, 1, 1))
                ? command.hireDate() : LocalDate.of(year, 1, 1);
        LocalDate end = "DEPARTURE_EFFECTIVE".equals(command.eventType())
                ? command.effectiveDate() : LocalDate.of(year, 12, 31);
        if (end.isBefore(start)) return 0;
        return Math.toIntExact(ChronoUnit.MONTHS.between(YearMonth.from(start), YearMonth.from(end)) + 1);
    }

    private AnnualLeaveLifecycleConsumption find(String eventId) {
        return consumptionMapper.selectOne(new LambdaQueryWrapper<AnnualLeaveLifecycleConsumption>()
                .eq(AnnualLeaveLifecycleConsumption::getEventId, eventId));
    }

    private AnnualLeaveLifecycleResult duplicate(AnnualLeaveLifecycleConsumption existing,
                                                 AnnualLeaveLifecycleCommand command) {
        boolean same = Objects.equals(existing.getEventType(), command.eventType())
                && Objects.equals(existing.getEmployeeId(), command.employeeId())
                && Objects.equals(existing.getHireDate(), command.hireDate())
                && Objects.equals(existing.getEffectiveDate(), command.effectiveDate());
        if (!same) throw new BusinessException(2_07_006, "eventId 已被其他年假生效事件使用");
        return new AnnualLeaveLifecycleResult(existing.getEmployeeId(), existing.getBalanceYear(),
                existing.getEntitlementHours(), existing.getRemainingHours(), existing.getOverdrawHours(),
                Boolean.TRUE.equals(existing.getManualSalaryAdjustmentRequired()), true);
    }

    private void validate(AnnualLeaveLifecycleCommand command) {
        if (command == null || command.eventId() == null || command.eventId().isBlank()
                || command.eventId().length() > 64 || !command.eventId().equals(command.eventId().trim())
                || !EVENT_TYPES.contains(command.eventType()) || command.employeeId() == null
                || command.employeeId() <= 0 || command.hireDate() == null || command.effectiveDate() == null
                || command.effectiveDate().isBefore(command.hireDate())) {
            throw new BusinessException(2_07_006, "年假生效事件参数不完整");
        }
    }
}
