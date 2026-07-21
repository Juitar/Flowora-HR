package com.flowora.hr.modules.profile.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.modules.profile.service.ProfileService;
import com.flowora.hr.modules.profile.vo.ProfilePayslipDetailView;
import com.flowora.hr.modules.profile.vo.ProfilePayslipListView;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static com.flowora.hr.modules.profile.controller.ProfileApiModels.*;

@RestController
@RequiredArgsConstructor
public class ProfileController {
    private final ProfileService profiles;
    private final PermissionGuard permissions;

    @GetMapping("/api/profile/me/dashboard")
    public Result<Map<String, Object>> dashboard() {
        permissions.require("profile:me:view");
        return Result.success(profiles.dashboard());
    }

    @GetMapping("/api/profile/me")
    public Result<Map<String, Object>> me() {
        permissions.require("profile:me:view");
        return Result.success(profiles.profile());
    }

    @PutMapping("/api/profile/me/editable-info")
    public Result<Void> update(@RequestBody Map<String, Object> body, @RequestParam Integer version) {
        permissions.require("profile:me:update");
        profiles.updateEditable(body, version);
        return Result.success(null);
    }

    @GetMapping("/api/profile/me/attendance")
    public Result<Map<String, Object>> attendance(@RequestParam String month) {
        permissions.require("profile:attendance:view");
        return Result.success(profiles.attendance(month));
    }

    @GetMapping("/api/profile/me/payslips")
    public Result<List<ProfilePayslipListView>> payslips(@RequestParam Integer year) {
        permissions.require("profile:payslip:view");
        return Result.success(profiles.payslips(year));
    }

    @GetMapping("/api/profile/me/payslips/{id}")
    public Result<ProfilePayslipDetailView> payslip(@PathVariable Long id,
                                               @RequestHeader(value = "X-Second-Factor-Ticket", required = false)
                                               String ticket) {
        permissions.require("profile:payslip:view");
        return Result.success(profiles.payslip(id, ticket));
    }

    @GetMapping("/api/profile/me/security/login-logs")
    public Result<List<LoginLogView>> loginLogs() {
        permissions.require("profile:security:manage");
        return Result.success(profiles.loginLogs().stream().map(ProfileApiModels::loginLog).toList());
    }

    @PutMapping("/api/profile/me/preferences")
    public Result<PreferenceView> preferences(@RequestBody PreferenceRequest preference) {
        permissions.require("profile:me:update");
        return Result.success(preference(profiles.preference(preference(preference))));
    }
}
