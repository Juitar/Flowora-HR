package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.AttendanceRecord;
import com.flowora.hr.modules.attendance.entity.RepairRequest;
import com.flowora.hr.modules.attendance.mapper.AttendanceRecordMapper;
import com.flowora.hr.modules.attendance.service.AttendanceRepairApprovalService;
import com.flowora.hr.modules.attendance.service.AttendanceSummaryRecalculationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AttendanceRepairApprovalServiceImpl implements AttendanceRepairApprovalService {
    private final AttendanceRecordMapper recordMapper;
    private final AttendanceSummaryRecalculationService recalculationService;

    public AttendanceRepairApprovalServiceImpl(AttendanceRecordMapper recordMapper,
                                               AttendanceSummaryRecalculationService recalculationService) {
        this.recordMapper = recordMapper;
        this.recalculationService = recalculationService;
    }

    @Override
    @Transactional
    public void applyApprovedRepair(RepairRequest request) {
        applyApprovedRepair(request, "MANUAL-REPAIR-" + (request == null ? "UNKNOWN" : request.getId()));
    }

    @Override
    @Transactional
    public void applyApprovedRepair(RepairRequest request, String eventId) {
        if (request == null || request.getEmployeeId() == null || request.getWorkDate() == null
                || request.getRepairTime() == null || request.getCheckType() == null) {
            throw new BusinessException(2_07_005, "补卡申请数据不完整");
        }
        AttendanceRecord record = recordMapper.selectOne(new LambdaQueryWrapper<AttendanceRecord>()
                .eq(AttendanceRecord::getEmployeeId, request.getEmployeeId())
                .eq(AttendanceRecord::getWorkDate, request.getWorkDate())
                .eq(AttendanceRecord::getCheckType, request.getCheckType()));
        if (record == null) {
            record = new AttendanceRecord();
            record.setEmployeeId(request.getEmployeeId());
            record.setWorkDate(request.getWorkDate());
            record.setCheckType(request.getCheckType());
            record.setCreateTime(LocalDateTime.now());
        }
        record.setCheckTime(request.getRepairTime());
        record.setStatus("REPAIRED");
        record.setAbnormalReason(null);
        if (record.getId() == null) {
            recordMapper.insert(record);
        } else {
            recordMapper.updateById(record);
        }
        recalculationService.recalculateOrPend(eventId, "REPAIR", request.getId(), request.getEmployeeId(),
                request.getWorkDate(), request.getWorkDate());
    }
}
