package com.flowora.hr.modules.organization.controller;

import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.organization.dto.CreatePositionRequest;
import com.flowora.hr.modules.organization.dto.UpdatePositionRequest;
import com.flowora.hr.modules.organization.service.PositionService;
import com.flowora.hr.modules.organization.vo.PositionVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/positions")
@RequiredArgsConstructor
@Validated
public class PositionController {
    private final PositionService positionService;

    @GetMapping
    @PreAuthorize("hasAuthority('org:position:view')")
    public Result<List<PositionVO>> list(
            @RequestParam(required = false) String sequence,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) @Size(max = 64) String keyword) {
        return Result.success(positionService.list(sequence, departmentId, keyword));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('org:position:manage')")
    public Result<PositionVO> create(@Valid @RequestBody CreatePositionRequest request) {
        return Result.success(positionService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('org:position:manage')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody UpdatePositionRequest request) {
        positionService.update(id, request);
        return Result.success(null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('org:position:manage')")
    public Result<Void> delete(@PathVariable Long id) {
        positionService.delete(id);
        return Result.success(null);
    }
}
