package com.flowora.hr.modules.system.service.impl;

import com.flowora.hr.modules.system.service.SystemHealthService;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class SystemHealthServiceImpl implements SystemHealthService {
    @Override
    public Map<String, String> getHealth() {
        return Map.of("status", "UP");
    }
}
