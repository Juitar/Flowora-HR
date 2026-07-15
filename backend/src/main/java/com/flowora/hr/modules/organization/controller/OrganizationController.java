package com.flowora.hr.modules.organization.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.organization.dto.UpdateNodeOrderRequest;
import com.flowora.hr.modules.organization.dto.ValidateOrganizationRequest;
import com.flowora.hr.modules.organization.enums.OrganizationLoadMode;
import com.flowora.hr.modules.organization.service.OrganizationCommandService;
import com.flowora.hr.modules.organization.service.OrganizationQueryService;
import com.flowora.hr.modules.organization.vo.OrganizationChildrenVO;
import com.flowora.hr.modules.organization.vo.OrganizationSearchResultVO;
import com.flowora.hr.modules.organization.vo.OrganizationTreeVO;
import com.flowora.hr.modules.organization.vo.OrganizationValidationVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/organization")
@RequiredArgsConstructor
@Validated
public class OrganizationController {
    private final OrganizationQueryService queryService;
    private final OrganizationCommandService commandService;

    @GetMapping("/tree")
    @PreAuthorize("hasAuthority('org:tree:view')")
    public Result<OrganizationTreeVO> tree(
            @RequestParam(required = false) Long rootNodeId,
            @RequestParam(defaultValue = "2") @Min(1) @Max(5) int depth,
            @RequestParam(defaultValue = "true") boolean includeEmployees,
            @RequestParam(required = false) List<String> employeeStatuses,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime effectiveTime,
            @RequestParam(defaultValue = "LAZY") String loadMode) {
        return Result.success(queryService.tree(rootNodeId, depth, includeEmployees,
                employeeStatuses == null ? Set.of() : new HashSet<>(employeeStatuses), effectiveTime,
                OrganizationLoadMode.parse(loadMode)));
    }

    @GetMapping("/nodes/{departmentNodeId}/children")
    @PreAuthorize("hasAuthority('org:tree:view')")
    public Result<OrganizationChildrenVO> children(
            @PathVariable Long departmentNodeId,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "100") @Min(1) @Max(200) int size,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime effectiveTime) {
        return Result.success(queryService.children(departmentNodeId, cursor, size, effectiveTime));
    }

    @GetMapping("/nodes/search")
    @PreAuthorize("hasAuthority('org:tree:view')")
    public Result<List<OrganizationSearchResultVO>> search(
            @RequestParam @Size(min = 1, max = 64) String keyword,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return Result.success(queryService.search(keyword, size));
    }

    @PutMapping("/nodes/{parentNodeId}/order")
    @PreAuthorize("hasAuthority('org:node:sort')")
    public Result<Void> updateOrder(@PathVariable Long parentNodeId,
                                    @Valid @RequestBody UpdateNodeOrderRequest request) {
        commandService.updateOrder(parentNodeId, request);
        return Result.success(null);
    }

    @PostMapping("/validate")
    @PreAuthorize("hasAnyAuthority('org:dept:view','org:dept:manage','org:employee:transfer')")
    public Result<OrganizationValidationVO> validate(@Valid @RequestBody ValidateOrganizationRequest request) {
        return Result.success(queryService.validate(request));
    }
}
