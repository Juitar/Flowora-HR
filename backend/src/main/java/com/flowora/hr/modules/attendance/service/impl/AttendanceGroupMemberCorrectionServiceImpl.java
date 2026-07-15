package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.AttendanceGroup;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupMapper;
import com.flowora.hr.modules.attendance.service.AttendanceGroupMemberCorrectionService;
import com.flowora.hr.modules.attendance.service.AttendanceGroupService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AttendanceGroupMemberCorrectionServiceImpl implements AttendanceGroupMemberCorrectionService {
    private static final Logger LOG = LoggerFactory.getLogger(AttendanceGroupMemberCorrectionServiceImpl.class);
    private final AttendanceGroupMapper groupMapper;
    private final AttendanceGroupService groupService;

    public AttendanceGroupMemberCorrectionServiceImpl(AttendanceGroupMapper groupMapper,
                                                      AttendanceGroupService groupService) {
        this.groupMapper = groupMapper;
        this.groupService = groupService;
    }

    @Override
    public int refreshEnabledGroups(Long operatorId) {
        if (operatorId == null || operatorId <= 0) {
            throw new BusinessException(2_07_003, "考勤组成员校正缺少系统操作人");
        }
        int refreshed = 0;
        for (AttendanceGroup group : groupMapper.selectList(new LambdaQueryWrapper<AttendanceGroup>()
                .eq(AttendanceGroup::getStatus, "ENABLED").orderByAsc(AttendanceGroup::getId))) {
            try {
                groupService.refreshMembers(group.getId(), operatorId);
                refreshed++;
            } catch (RuntimeException exception) {
                LOG.warn("考勤组成员快照定时校正失败，groupId={}, failureType={}",
                        group.getId(), exception.getClass().getSimpleName());
            }
        }
        return refreshed;
    }
}
