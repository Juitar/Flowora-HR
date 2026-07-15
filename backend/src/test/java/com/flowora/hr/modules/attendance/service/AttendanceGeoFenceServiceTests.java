package com.flowora.hr.modules.attendance.service;

import com.flowora.hr.modules.attendance.service.impl.AttendanceGeoFenceServiceImpl;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AttendanceGeoFenceServiceTests {
    @Test
    void calculatesShortDistanceInMeters() {
        double distance = AttendanceGeoFenceServiceImpl.distanceMeters(39.916527, 116.397128, 39.916527, 116.397228);
        assertTrue(distance > 0 && distance < 20);
    }
}
