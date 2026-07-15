package com.flowora.hr.modules.profile.controller;
import com.flowora.hr.common.result.Result; import com.flowora.hr.modules.profile.service.ProfileService; import lombok.RequiredArgsConstructor; import org.springframework.web.bind.annotation.*; import java.util.*; import static com.flowora.hr.modules.profile.controller.ProfileApiModels.*;
@RestController @RequiredArgsConstructor public class ProfileController {private final ProfileService profiles;
 @GetMapping("/api/profile/me/dashboard") public Result<Map<String,Object>> dashboard(){return Result.success(profiles.dashboard());}
 @GetMapping("/api/profile/me") public Result<Map<String,Object>> me(){return Result.success(profiles.profile());}
 @PutMapping("/api/profile/me/editable-info") public Result<Void> update(@RequestBody Map<String,Object> body,@RequestParam(required=false)Integer version){profiles.updateEditable(body,version);return Result.success(null);}
 @GetMapping("/api/profile/me/attendance") public Result<Map<String,Object>> attendance(@RequestParam String month){return Result.success(profiles.attendance(month));}
 @GetMapping("/api/profile/me/payslips") public Result<List<Map<String,Object>>> payslips(@RequestParam Integer year){return Result.success(profiles.payslips(year));}
 @GetMapping("/api/profile/me/payslips/{id}") public Result<Map<String,Object>> payslip(@PathVariable Long id,@RequestHeader(value="X-Second-Factor-Ticket",required=false)String ticket){return Result.success(profiles.payslip(id,ticket));}
 @GetMapping("/api/profile/me/security/login-logs") public Result<List<LoginLogView>> loginLogs(){return Result.success(profiles.loginLogs().stream().map(ProfileApiModels::loginLog).toList());}
 @PutMapping("/api/profile/me/preferences") public Result<PreferenceView> preferences(@RequestBody PreferenceRequest preference){return Result.success(preference(profiles.preference(preference(preference))));}
}
