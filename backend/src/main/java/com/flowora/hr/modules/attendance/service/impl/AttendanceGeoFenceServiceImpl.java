package com.flowora.hr.modules.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.modules.attendance.entity.AttendanceGroupPoint;
import com.flowora.hr.modules.attendance.mapper.AttendanceGroupPointMapper;
import com.flowora.hr.modules.attendance.service.AttendanceGeoFenceService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class AttendanceGeoFenceServiceImpl implements AttendanceGeoFenceService {
    private static final double EARTH_RADIUS_METERS = 6_371_000D;
    private final AttendanceGroupPointMapper pointMapper;

    public AttendanceGeoFenceServiceImpl(AttendanceGroupPointMapper pointMapper) {
        this.pointMapper = pointMapper;
    }

    @Override
    public boolean isInsideAnyEnabledPoint(Long groupId, BigDecimal longitude, BigDecimal latitude) {
        return pointMapper.selectList(new LambdaQueryWrapper<AttendanceGroupPoint>()
                        .eq(AttendanceGroupPoint::getGroupId, groupId)
                        .eq(AttendanceGroupPoint::getStatus, "ENABLED"))
                .stream().anyMatch(point -> distanceMeters(latitude.doubleValue(), longitude.doubleValue(),
                        point.getLatitude().doubleValue(), point.getLongitude().doubleValue()) <= point.getRadiusMeters());
    }

    public static double distanceMeters(double latitude1, double longitude1, double latitude2, double longitude2) {
        double latitudeDelta = Math.toRadians(latitude2 - latitude1);
        double longitudeDelta = Math.toRadians(longitude2 - longitude1);
        double a = Math.sin(latitudeDelta / 2) * Math.sin(latitudeDelta / 2)
                + Math.cos(Math.toRadians(latitude1)) * Math.cos(Math.toRadians(latitude2))
                * Math.sin(longitudeDelta / 2) * Math.sin(longitudeDelta / 2);
        return EARTH_RADIUS_METERS * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
