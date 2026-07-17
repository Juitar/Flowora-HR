package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.dto.CheckinCommand;
import com.flowora.hr.modules.attendance.vo.CheckinResult;
import com.flowora.hr.modules.attendance.vo.TodayCheckinStatusView;
import com.flowora.hr.modules.attendance.entity.AttendanceRecord;
import com.flowora.hr.modules.attendance.mapper.AttendanceRecordMapper;
import com.flowora.hr.modules.attendance.service.AttendanceCheckinService;
import com.flowora.hr.modules.attendance.service.AttendanceGeoFenceService;
import com.flowora.hr.modules.attendance.service.AttendanceRuleResolver;
import com.flowora.hr.modules.attendance.service.WorkCalendarQueryService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AttendanceCheckinServiceImpl implements AttendanceCheckinService {
    private static final Logger LOG = LoggerFactory.getLogger(AttendanceCheckinServiceImpl.class);
    private static final Set<String> CHECK_TYPES = Set.of("ON_DUTY", "OFF_DUTY");
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end", Long.class);

    private final AttendanceRecordMapper recordMapper;
    private final WorkCalendarQueryService calendarQueryService;
    private final AttendanceRuleResolver ruleResolver;
    private final AttendanceGeoFenceService geoFenceService;
    private final StringRedisTemplate redisTemplate;

    public AttendanceCheckinServiceImpl(AttendanceRecordMapper recordMapper,
                                        WorkCalendarQueryService calendarQueryService,
                                        AttendanceRuleResolver ruleResolver,
                                        AttendanceGeoFenceService geoFenceService,
                                        StringRedisTemplate redisTemplate) {
        this.recordMapper = recordMapper;
        this.calendarQueryService = calendarQueryService;
        this.ruleResolver = ruleResolver;
        this.geoFenceService = geoFenceService;
        this.redisTemplate = redisTemplate;
    }

    @Override
    public TodayCheckinStatusView todayStatus(Long employeeId) {
        if (employeeId == null || employeeId <= 0) {
            throw invalid("当前账号尚未关联有效员工");
        }
        LocalDate workDate = LocalDate.now();
        if (!calendarQueryService.isWorkday(workDate)) {
            return new TodayCheckinStatusView(workDate, false, "NON_WORKDAY", "NONE", null, null);
        }
        var rule = ruleResolver.resolve(employeeId, workDate);
        if (rule.isField()) {
            return new TodayCheckinStatusView(workDate, false, "FIELD", "NONE", null, null);
        }
        List<AttendanceRecord> records = recordMapper.selectList(new LambdaQueryWrapper<AttendanceRecord>()
                .eq(AttendanceRecord::getEmployeeId, employeeId)
                .eq(AttendanceRecord::getWorkDate, workDate)
                .in(AttendanceRecord::getCheckType, CHECK_TYPES)
                .orderByAsc(AttendanceRecord::getCheckTime));
        AttendanceRecord onDuty = records.stream()
                .filter(record -> "ON_DUTY".equals(record.getCheckType())).findFirst().orElse(null);
        AttendanceRecord offDuty = records.stream()
                .filter(record -> "OFF_DUTY".equals(record.getCheckType())).findFirst().orElse(null);
        String nextAction = onDuty == null ? "ON_DUTY" : offDuty == null ? "OFF_DUTY" : "COMPLETED";
        return new TodayCheckinStatusView(workDate, true, null, nextAction,
                statusRecord(onDuty), statusRecord(offDuty));
    }

    @Override
    @Transactional
    public CheckinResult checkin(Long employeeId, CheckinCommand command) {
        if (!CHECK_TYPES.contains(command.getCheckType())) {
            throw invalid("打卡类型不合法");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDate workDate = now.toLocalDate();
        if (!calendarQueryService.isWorkday(workDate)) {
            return noCheck("NON_WORKDAY", now);
        }
        var rule = ruleResolver.resolve(employeeId, workDate);
        if (rule.isField()) {
            return noCheck("FIELD", now);
        }
        validateWindow(command.getCheckType(), now.toLocalTime(), rule);
        if (rule.needGps() && !geoFenceService.isInsideAnyEnabledPoint(rule.groupId(), command.getLongitude(), command.getLatitude())) {
            throw invalid("当前位置不在允许的打卡范围内");
        }
        String lockKey = "lock:attendance:check:" + employeeId + ":" + workDate + ":" + command.getCheckType();
        String lockToken = UUID.randomUUID().toString();
        if (!Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(lockKey, lockToken, Duration.ofSeconds(3)))) {
            throw duplicate();
        }
        try {
            if (recordMapper.selectCount(new LambdaQueryWrapper<AttendanceRecord>()
                    .eq(AttendanceRecord::getEmployeeId, employeeId)
                    .eq(AttendanceRecord::getWorkDate, workDate)
                    .eq(AttendanceRecord::getCheckType, command.getCheckType())) > 0) {
                throw duplicate();
            }
            AttendanceRecord record = new AttendanceRecord();
            record.setEmployeeId(employeeId);
            record.setWorkDate(workDate);
            record.setCheckType(command.getCheckType());
            record.setCheckTime(now);
            record.setLongitude(command.getLongitude());
            record.setLatitude(command.getLatitude());
            record.setDeviceId(command.getDeviceId());
            setInitialStatus(record, rule, now.toLocalTime());
            record.setIsDeleted(0);
            record.setCreateTime(now);
            try {
                recordMapper.insert(record);
            } catch (DuplicateKeyException exception) {
                throw duplicate();
            }
            return CheckinResult.builder().checkRequired(true).recordId(record.getId())
                    .status(record.getStatus()).reason(record.getAbnormalReason()).checkTime(now).build();
        } finally {
            try {
                redisTemplate.execute(UNLOCK_SCRIPT, List.of(lockKey), lockToken);
            } catch (RuntimeException exception) {
                LOG.warn("考勤打卡防重锁释放失败，等待 TTL 自动释放，employeeId={}, workDate={}, checkType={}, failureType={}",
                        employeeId, workDate, command.getCheckType(), exception.getClass().getSimpleName());
            }
        }
    }

    private void validateWindow(String checkType, LocalTime time, AttendanceRuleResolver.AttendanceRule rule) {
        if ("ON_DUTY".equals(checkType) && rule.checkinStartTime() != null && time.isBefore(rule.checkinStartTime())) {
            throw invalid("尚未到上班打卡开放时间");
        }
        if ("OFF_DUTY".equals(checkType) && rule.checkoutEndTime() != null && time.isAfter(rule.checkoutEndTime())) {
            throw invalid("已超过下班打卡截止时间");
        }
    }

    private void setInitialStatus(AttendanceRecord record, AttendanceRuleResolver.AttendanceRule rule, LocalTime time) {
        if ("FIXED".equals(rule.workType()) && "ON_DUTY".equals(record.getCheckType()) && rule.onDutyTime() != null
                && time.isAfter(rule.onDutyTime().plusMinutes(rule.lateThresholdMinutes()))) {
            record.setStatus("ABNORMAL");
            record.setAbnormalReason("LATE");
        } else if ("FIXED".equals(rule.workType()) && "OFF_DUTY".equals(record.getCheckType()) && rule.offDutyTime() != null
                && time.isBefore(rule.offDutyTime().minusMinutes(rule.earlyLeaveThresholdMinutes()))) {
            record.setStatus("ABNORMAL");
            record.setAbnormalReason("EARLY_LEAVE");
        } else {
            record.setStatus("NORMAL");
        }
    }

    private CheckinResult noCheck(String reason, LocalDateTime now) {
        return CheckinResult.builder().checkRequired(false).status("NO_CHECK_REQUIRED").reason(reason).checkTime(now).build();
    }

    private TodayCheckinStatusView.CheckinRecordView statusRecord(AttendanceRecord record) {
        if (record == null) return null;
        return new TodayCheckinStatusView.CheckinRecordView(record.getId(), record.getCheckType(),
                record.getCheckTime(), record.getStatus(), record.getAbnormalReason());
    }

    private BusinessException invalid(String message) {
        return new BusinessException(2_07_004, message);
    }

    private BusinessException duplicate() {
        return new BusinessException(2_07_004, "请勿重复打卡");
    }
}
