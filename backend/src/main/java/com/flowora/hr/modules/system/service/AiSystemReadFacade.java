package com.flowora.hr.modules.system.service;
import java.util.List; import java.util.Map;
public interface AiSystemReadFacade { List<Map<String,Object>> failedJobs(int limit); Map<String,Object> auditAnomalies(int limit); Map<String,Object> parameterMeaning(String key); }
