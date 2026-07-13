package com.flowora.hr.service.system.impl;

import com.flowora.hr.service.system.SystemHealthService;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class SystemHealthServiceImpl implements SystemHealthService {
    @Override
    public Map<String, String> getHealth() {
        return Map.of("status", "UP");
    }
}
