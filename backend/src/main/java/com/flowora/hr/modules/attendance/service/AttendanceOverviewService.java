package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.vo.AttendanceOverviewView;

import java.util.List;

public interface AttendanceOverviewService {
    AttendanceOverviewView overview(List<Long> employeeIds, String month);
}
