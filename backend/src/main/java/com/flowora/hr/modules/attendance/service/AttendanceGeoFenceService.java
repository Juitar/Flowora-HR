package com.flowora.hr.modules.attendance.service;

import java.math.BigDecimal;

public interface AttendanceGeoFenceService {
    boolean isInsideAnyEnabledPoint(Long groupId, BigDecimal longitude, BigDecimal latitude);
}
