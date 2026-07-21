package com.flowora.hr.modules.system.service;
import com.flowora.hr.modules.system.entity.SysConfig;
import java.util.List;
public interface SystemConfigService { String getString(String key, String defaultValue); List<SysConfig> list(); SysConfig update(Long id, String value); }
