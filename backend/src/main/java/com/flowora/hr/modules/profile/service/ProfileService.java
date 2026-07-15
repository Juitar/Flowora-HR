package com.flowora.hr.modules.profile.service;
import com.flowora.hr.modules.profile.entity.SysUserPreference; import com.flowora.hr.modules.system.entity.SysLoginLog; import java.util.*;
public interface ProfileService { Map<String,Object> dashboard(); Map<String,Object> profile(); Map<String,Object> attendance(String month); List<Map<String,Object>> payslips(Integer year); Map<String,Object> payslip(Long id,String secondFactorTicket); List<SysLoginLog> loginLogs(); void updateEditable(Map<String,Object> value,Integer version); SysUserPreference preference(SysUserPreference preference); }
