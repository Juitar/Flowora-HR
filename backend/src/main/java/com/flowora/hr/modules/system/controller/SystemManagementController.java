package com.flowora.hr.modules.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.result.Result;
import com.flowora.hr.modules.system.entity.SysConfig;
import com.flowora.hr.modules.system.entity.SysDictItem;
import com.flowora.hr.modules.system.entity.SysJob;
import com.flowora.hr.modules.system.entity.SysJobLog;
import com.flowora.hr.modules.system.entity.SystemAuditLog;
import com.flowora.hr.modules.system.mapper.SysJobLogMapper;
import com.flowora.hr.modules.system.mapper.SysJobMapper;
import com.flowora.hr.modules.system.mapper.SystemAuditLogMapper;
import com.flowora.hr.modules.system.service.DictionaryQueryService;
import com.flowora.hr.modules.system.service.SystemConfigService;
import com.flowora.hr.modules.system.service.SystemJobService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequiredArgsConstructor
public class SystemManagementController {
    private final SystemConfigService configs; private final DictionaryQueryService dictionaries; private final SystemAuditLogMapper auditMapper;
    private final SysJobMapper jobMapper; private final SysJobLogMapper jobLogMapper; private final SystemJobService jobs;
    @GetMapping("/api/admin/system/configs") public Result<List<SysConfig>> configs() { return Result.success(configs.list()); }
    @PutMapping("/api/admin/system/configs/{id}") public Result<SysConfig> updateConfig(@PathVariable Long id, @RequestBody @NotBlank String value) { return Result.success(configs.update(id, value)); }
    @GetMapping("/api/system/dicts/{dictCode}") public Result<List<SysDictItem>> dictionary(@PathVariable String dictCode) { return Result.success(dictionaries.enabledItems(dictCode)); }
    @GetMapping("/api/admin/system/audit-logs") public Result<List<SystemAuditLog>> auditLogs() { return Result.success(auditMapper.selectList(new LambdaQueryWrapper<SystemAuditLog>().orderByDesc(SystemAuditLog::getCreateTime).last("LIMIT 200"))); }
    @GetMapping("/api/admin/system/jobs") public Result<List<SysJob>> jobs() { return Result.success(jobMapper.selectList(new LambdaQueryWrapper<SysJob>().eq(SysJob::getIsDeleted, 0))); }
    @PostMapping("/api/admin/system/jobs/{id}/trigger") public Result<Void> trigger(@PathVariable Long id) { jobs.trigger(jobMapper.selectById(id), "MANUAL"); return Result.success(null); }
    @GetMapping("/api/admin/system/job-logs") public Result<List<SysJobLog>> jobLogs() { return Result.success(jobLogMapper.selectList(new LambdaQueryWrapper<SysJobLog>().orderByDesc(SysJobLog::getStartTime).last("LIMIT 200"))); }
}
