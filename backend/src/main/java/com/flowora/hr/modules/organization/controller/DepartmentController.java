package com.flowora.hr.modules.organization.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.organization.dto.CreateDepartmentRequest;
import com.flowora.hr.modules.organization.dto.MergeDepartmentPreviewRequest;
import com.flowora.hr.modules.organization.dto.MergeDepartmentRequest;
import com.flowora.hr.modules.organization.dto.MoveDepartmentRequest;
import com.flowora.hr.modules.organization.dto.UpdateDepartmentRequest;
import com.flowora.hr.modules.organization.dto.SetDepartmentManagerRequest;
import com.flowora.hr.modules.organization.service.DepartmentService;
import com.flowora.hr.modules.organization.service.OrganizationCommandService;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.organization.vo.DepartmentVO;
import com.flowora.hr.modules.organization.vo.DepartmentManagerCandidateVO;
import com.flowora.hr.modules.organization.vo.MergePreviewVO;
import com.flowora.hr.modules.organization.vo.MergeResultVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/departments")
@RequiredArgsConstructor
public class DepartmentController {
    private final DepartmentService departmentService;
    private final OrganizationQueryService queryService;
    private final OrganizationCommandService commandService;

    @GetMapping("/tree")
    @PreAuthorize("hasAuthority('org:dept:view')")
    public Result<List<DepartmentVO>> tree(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime effectiveTime) {
        return Result.success(queryService.departmentTree(effectiveTime));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('org:dept:view')")
    public Result<DepartmentVO> get(@PathVariable Long id) {
        return Result.success(departmentService.get(id));
    }

    @GetMapping("/{id}/manager-candidates")
    @PreAuthorize("hasAuthority('org:dept:manage')")
    public Result<List<DepartmentManagerCandidateVO>> managerCandidates(@PathVariable Long id) {
        return Result.success(departmentService.managerCandidates(id));
    }

    @PutMapping("/{id}/manager")
    @PreAuthorize("hasAuthority('org:dept:manage')")
    public Result<Void> setManager(@PathVariable Long id, @RequestBody SetDepartmentManagerRequest request) {
        departmentService.setManager(id, request.managerId());
        return Result.success(null);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('org:dept:manage')")
    public Result<DepartmentVO> create(@Valid @RequestBody CreateDepartmentRequest request) {
        return Result.success(departmentService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('org:dept:manage')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody UpdateDepartmentRequest request) {
        departmentService.update(id, request);
        return Result.success(null);
    }

    @PostMapping("/{id}/move")
    @PreAuthorize("hasAuthority('org:department:move')")
    public Result<Void> move(@PathVariable Long id, @Valid @RequestBody MoveDepartmentRequest request) {
        departmentService.move(id, request);
        return Result.success(null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('org:dept:manage')")
    public Result<Void> delete(@PathVariable Long id) {
        departmentService.delete(id);
        return Result.success(null);
    }

    @PostMapping("/merge/preview")
    @PreAuthorize("hasAuthority('org:dept:merge')")
    public Result<MergePreviewVO> previewMerge(@Valid @RequestBody MergeDepartmentPreviewRequest request) {
        return Result.success(commandService.previewMerge(request));
    }

    @PostMapping("/merge/execute")
    @PreAuthorize("hasAuthority('org:dept:merge')")
    public Result<MergeResultVO> merge(@Valid @RequestBody MergeDepartmentRequest request) {
        return Result.success(commandService.merge(request));
    }
}
