package com.flowora.hr.modules.salary.service;

import java.util.List;
import java.util.Map;

public interface AiSalaryReadFacade {
    List<Map<String, Object>> batchStatuses(String month, int size);
    List<Map<String, Object>> batchAnomalies(String month, int size);
    Map<String, Object> costSummary(String month);
}
