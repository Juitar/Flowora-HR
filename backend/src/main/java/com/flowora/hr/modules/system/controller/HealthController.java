package com.flowora.hr.modules.system.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.system.service.SystemHealthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system")
public class HealthController {
    private final SystemHealthService systemHealthService;

    public HealthController(SystemHealthService systemHealthService) {
        this.systemHealthService = systemHealthService;
    }

    @GetMapping("/health")
    public Result<?> health() {
        return Result.success(systemHealthService.getHealth());
    }
}
