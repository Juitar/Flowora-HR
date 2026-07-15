package com.flowora.hr.modules.process.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.dto.CancelProcessRequest;
import com.flowora.hr.modules.process.dto.StartProcessRequest;
import com.flowora.hr.modules.process.dto.TaskActionRequest;
import com.flowora.hr.modules.process.dto.UrgeTaskRequest;
import com.flowora.hr.modules.process.service.ProcessApplicationService;
import com.flowora.hr.modules.process.service.ProcessDefinitionQueryService;
import com.flowora.hr.modules.process.vo.PageVO;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;
import com.flowora.hr.modules.process.vo.ProcessInstanceVO;
import com.flowora.hr.modules.process.vo.ProcessTaskVO;
import com.flowora.hr.modules.process.vo.ProcessDefinitionVO;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/process")
public class ProcessController {
    private final ProcessApplicationService processService;
    private final ProcessDefinitionQueryService definitionQueryService;

    public ProcessController(ProcessApplicationService processService,
                             ProcessDefinitionQueryService definitionQueryService) {
        this.processService = processService;
        this.definitionQueryService = definitionQueryService;
    }

    @GetMapping("/definitions")
    @PreAuthorize("hasAuthority('process:task:list')")
    public Result<List<ProcessDefinitionVO>> definitions() {
        return Result.success(definitionQueryService.list());
    }

    @PostMapping("/instances")
    @PreAuthorize("hasAuthority('process:instance:start')")
    public Result<ProcessDetailVO> start(@Valid @RequestBody StartProcessRequest request,
                                         @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.start(request, principal));
    }

    @GetMapping("/tasks/my-pending")
    @PreAuthorize("hasAuthority('process:task:list')")
    public Result<PageVO<ProcessTaskVO>> pending(@RequestParam(defaultValue = "1") long page,
                                                 @RequestParam(defaultValue = "20") long pageSize,
                                                 @RequestParam(required = false) String processType,
                                                 @RequestParam(required = false) String keyword,
                                                 @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.myPending(page, pageSize, processType, keyword, principal));
    }

    @GetMapping("/tasks/my-completed")
    @PreAuthorize("hasAuthority('process:task:list')")
    public Result<PageVO<ProcessTaskVO>> completed(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "20") long pageSize,
                                                   @RequestParam(required = false) String processType,
                                                   @RequestParam(required = false) String status,
                                                   @RequestParam(required = false) String keyword,
                                                   @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.myCompleted(page, pageSize, processType, status, keyword, principal));
    }

    @GetMapping("/instances/my")
    @PreAuthorize("hasAuthority('process:instance:view')")
    public Result<PageVO<ProcessInstanceVO>> myInstances(@RequestParam(defaultValue = "1") long page,
                                                         @RequestParam(defaultValue = "20") long pageSize,
                                                         @RequestParam(required = false) String processType,
                                                         @RequestParam(required = false) String status,
                                                         @RequestParam(required = false) String keyword,
                                                         @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.myInstances(page, pageSize, processType, status, keyword, principal));
    }

    @GetMapping("/instances/{id}")
    @PreAuthorize("hasAuthority('process:instance:view')")
    public Result<ProcessDetailVO> detail(@PathVariable Long id,
                                          @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.detail(id, principal));
    }

    @PostMapping("/tasks/{id}/approve")
    @PreAuthorize("hasAuthority('process:task:approve')")
    public Result<ProcessDetailVO> approve(@PathVariable Long id,
                                           @Valid @RequestBody TaskActionRequest request,
                                           @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.approve(id, request, principal));
    }

    @PostMapping("/tasks/{id}/reject")
    @PreAuthorize("hasAuthority('process:task:reject')")
    public Result<ProcessDetailVO> reject(@PathVariable Long id,
                                          @Valid @RequestBody TaskActionRequest request,
                                          @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.reject(id, request, principal));
    }

    @PostMapping("/tasks/{id}/urge")
    @PreAuthorize("hasAuthority('process:task:urge')")
    public Result<ProcessDetailVO> urge(@PathVariable Long id,
                                        @Valid @RequestBody UrgeTaskRequest request,
                                        @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.urge(id, request, principal));
    }

    @PostMapping("/instances/{id}/cancel")
    @PreAuthorize("hasAuthority('process:instance:cancel')")
    public Result<ProcessDetailVO> cancel(@PathVariable Long id,
                                          @Valid @RequestBody CancelProcessRequest request,
                                          @AuthenticationPrincipal AuthPrincipal principal) {
        return Result.success(processService.cancel(id, request, principal));
    }
}
