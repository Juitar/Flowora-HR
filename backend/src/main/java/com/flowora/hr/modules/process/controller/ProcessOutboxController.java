package com.flowora.hr.modules.process.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.model.ProcessOutboxStatus;
import com.flowora.hr.modules.process.service.ProcessOutboxManagementService;
import com.flowora.hr.modules.process.vo.PageVO;
import com.flowora.hr.modules.process.vo.ProcessOutboxEventVO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/process/outbox-events")
@PreAuthorize("hasAuthority('process:outbox:manage')")
public class ProcessOutboxController {
    private final ProcessOutboxManagementService managementService;

    public ProcessOutboxController(ProcessOutboxManagementService managementService) {
        this.managementService = managementService;
    }

    @GetMapping
    public Result<PageVO<ProcessOutboxEventVO>> list(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long pageSize,
            @RequestParam(required = false) ProcessOutboxStatus status,
            @RequestParam(required = false) String eventType) {
        return Result.success(managementService.list(page, pageSize, status, eventType));
    }

    @PostMapping("/{id}/retry")
    public Result<ProcessOutboxEventVO> retry(@PathVariable Long id,
                                              @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(managementService.retry(id, principal));
    }
}
