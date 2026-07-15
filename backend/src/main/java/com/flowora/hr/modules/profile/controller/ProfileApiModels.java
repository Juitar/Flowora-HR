package com.flowora.hr.modules.profile.controller;

import com.flowora.hr.modules.profile.entity.SysUserPreference;
import com.flowora.hr.modules.system.entity.SysLoginLog;
import java.time.LocalDateTime;

public final class ProfileApiModels {
    private ProfileApiModels() {}
    public record PreferenceRequest(String dashboardLayout, String notifyPreferences, String theme, Integer version) {}
    public record PreferenceView(String dashboardLayout, String notifyPreferences, String theme, Integer version) {}
    public record LoginLogView(Long id, String loginIp, String userAgent, String loginResult, String failReason, LocalDateTime loginTime) {}
    public static SysUserPreference preference(PreferenceRequest request) { SysUserPreference value=new SysUserPreference();value.setDashboardLayout(request.dashboardLayout());value.setNotifyPreferences(request.notifyPreferences());value.setTheme(request.theme());value.setVersion(request.version());return value; }
    public static PreferenceView preference(SysUserPreference value) { return new PreferenceView(value.getDashboardLayout(),value.getNotifyPreferences(),value.getTheme(),value.getVersion()); }
    public static LoginLogView loginLog(SysLoginLog value) { return new LoginLogView(value.getId(),value.getLoginIp(),value.getUserAgent(),value.getLoginResult(),value.getFailReason(),value.getLoginTime()); }
}
