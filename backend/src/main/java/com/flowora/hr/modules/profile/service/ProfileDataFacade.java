package com.flowora.hr.modules.profile.service;
import java.util.*;
/** Minimal cross-module read contract. Real employee, attendance, payroll and approval modules replace the development bean. */
public interface ProfileDataFacade { Map<String,Object> profile(Long employeeId); Map<String,Object> attendance(Long employeeId,String month); List<Map<String,Object>> payslips(Long employeeId,Integer year); Optional<Map<String,Object>> payslip(Long employeeId,Long payslipId); Map<String,Object> dashboard(Long employeeId); void updateEditableInfo(Long employeeId,Map<String,Object> changes,Integer version); }
