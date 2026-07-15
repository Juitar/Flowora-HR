package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.common.result.PageResult;
import com.flowora.hr.modules.attendance.dto.AttendanceGroupCommand;
import com.flowora.hr.modules.attendance.vo.AttendanceGroupView;

public interface AttendanceGroupService {
    AttendanceGroupView create(AttendanceGroupCommand command, Long operatorId);

    AttendanceGroupView update(Long id, AttendanceGroupCommand command, Long operatorId);

    AttendanceGroupView get(Long id);

    void refreshMembers(Long id, Long operatorId);

    PageResult<AttendanceGroupView> page(long page, long size, String status, String keyword,
                                         String sortBy, boolean ascending);
}
