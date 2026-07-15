package com.flowora.hr.modules.profile.service;
import java.util.Map;

/** Employee-owned data exposed to the personal-center aggregation. */
public interface ProfileDataFacade {
 Map<String,Object> profile(Long employeeId);
 void updateEditableInfo(Long employeeId,Map<String,Object> changes,Integer version);
}
