package com.flowora.hr.modules.system.service;

import com.flowora.hr.modules.system.entity.SysLoginLog;
import java.util.List;

public interface LoginLogQueryService {
    List<SysLoginLog> byUser(Long userId, int limit);
}
