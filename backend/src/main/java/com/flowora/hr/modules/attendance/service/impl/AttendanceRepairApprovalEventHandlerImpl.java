package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.AttendanceCallbackEventConsumption;
import com.flowora.hr.modules.attendance.entity.RepairRequest;
import com.flowora.hr.modules.attendance.event.AttendanceApprovalCompletedEvent;
import com.flowora.hr.modules.attendance.mapper.AttendanceCallbackEventConsumptionMapper;
import com.flowora.hr.modules.attendance.mapper.RepairRequestMapper;
import com.flowora.hr.modules.attendance.service.AttendanceRepairApprovalEventHandler;
import com.flowora.hr.modules.attendance.service.AttendanceRepairApprovalService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class AttendanceRepairApprovalEventHandlerImpl implements AttendanceRepairApprovalEventHandler {
    private static final Map<String, String> RESULT_STATUS = Map.of(
            "APPROVED", "APPROVED",
            "REJECTED", "REJECTED",
            "CANCELLED", "CANCELED",
            "TERMINATED", "TERMINATED"
    );

    private final AttendanceCallbackEventConsumptionMapper consumptionMapper;
    private final RepairRequestMapper requestMapper;
    private final AttendanceRepairApprovalService repairApprovalService;

    public AttendanceRepairApprovalEventHandlerImpl(AttendanceCallbackEventConsumptionMapper consumptionMapper,
                                                     RepairRequestMapper requestMapper,
                                                     AttendanceRepairApprovalService repairApprovalService) {
        this.consumptionMapper = consumptionMapper;
        this.requestMapper = requestMapper;
        this.repairApprovalService = repairApprovalService;
    }

    @Override
    @Transactional
    public boolean handle(AttendanceApprovalCompletedEvent event) {
        validateEnvelope(event);
        if (consumptionMapper.selectCount(new LambdaQueryWrapper<AttendanceCallbackEventConsumption>()
                .eq(AttendanceCallbackEventConsumption::getEventId, event.eventId())) > 0) {
            return false;
        }
        RepairRequest request = requestMapper.selectById(event.businessId());
        if (request == null || !event.processInstanceId().equals(request.getProcessInstanceId())
                || !event.businessCode().equals(request.getBusinessCode())) {
            throw new BusinessException(2_07_005, "补卡审批事件与业务申请不匹配");
        }
        if (!"APPROVING".equals(request.getApprovalStatus())) {
            throw new BusinessException(2_07_005, "补卡申请状态不允许消费审批结果");
        }

        AttendanceCallbackEventConsumption consumption = new AttendanceCallbackEventConsumption();
        consumption.setEventId(event.eventId());
        consumption.setProcessInstanceId(event.processInstanceId());
        consumption.setBusinessType("REPAIR");
        consumption.setBusinessId(event.businessId());
        consumption.setProcessedTime(event.occurredAt());
        consumptionMapper.insert(consumption);

        String targetStatus = RESULT_STATUS.get(event.result());
        if ("APPROVED".equals(targetStatus)) {
            repairApprovalService.applyApprovedRepair(request, event.eventId());
        }
        request.setApprovalStatus(targetStatus);
        request.setApproveTime(event.occurredAt());
        if (requestMapper.updateById(request) != 1) {
            throw new BusinessException(2_07_005, "补卡审批结果回写失败");
        }
        return true;
    }

    private void validateEnvelope(AttendanceApprovalCompletedEvent event) {
        if (event == null || event.eventId() == null || event.eventId().isBlank()
                || event.processInstanceId() == null || event.businessId() == null
                || event.businessCode() == null || event.occurredAt() == null
                || !"CHECKIN_FIX_APPROVAL".equals(event.processType())
                || !"ATTENDANCE".equals(event.businessModule())
                || !"attendanceRepairCallback".equals(event.callbackKey())
                || !RESULT_STATUS.containsKey(event.result())) {
            throw new BusinessException(2_07_005, "补卡审批完成事件不合法");
        }
    }
}
