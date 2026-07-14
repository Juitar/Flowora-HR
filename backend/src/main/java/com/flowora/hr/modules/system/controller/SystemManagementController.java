package com.flowora.hr.modules.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.result.Result;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.modules.system.entity.SysConfig;
import com.flowora.hr.modules.system.entity.SysDictItem;
import com.flowora.hr.modules.system.entity.SysDictType;
import com.flowora.hr.modules.system.entity.SysJob;
import com.flowora.hr.modules.system.entity.SysJobLog;
import com.flowora.hr.modules.system.entity.SysLoginLog;
import com.flowora.hr.modules.system.entity.SystemAuditLog;
import com.flowora.hr.modules.system.mapper.SysJobLogMapper;
import com.flowora.hr.modules.system.mapper.SysJobMapper;
import com.flowora.hr.modules.system.mapper.SysLoginLogMapper;
import com.flowora.hr.modules.system.mapper.SysDictTypeMapper;
import com.flowora.hr.modules.system.mapper.SysDictItemMapper;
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
    private final SysJobMapper jobMapper; private final SysJobLogMapper jobLogMapper; private final SysLoginLogMapper loginLogMapper; private final SysDictTypeMapper dictTypeMapper; private final SysDictItemMapper dictItemMapper; private final SystemJobService jobs; private final PermissionGuard permissions;
    @GetMapping("/api/admin/system/configs") public Result<List<SysConfig>> configs() { permissions.require("sys:param:manage"); return Result.success(configs.list()); }
    @PutMapping("/api/admin/system/configs/{id}") public Result<SysConfig> updateConfig(@PathVariable Long id, @RequestBody @NotBlank String value) { permissions.require("sys:param:manage"); return Result.success(configs.update(id, value)); }
    @GetMapping("/api/system/dicts/{dictCode}") public Result<List<SysDictItem>> dictionary(@PathVariable String dictCode) { return Result.success(dictionaries.enabledItems(dictCode)); }
    @GetMapping("/api/admin/system/dicts") public Result<List<com.flowora.hr.modules.system.entity.SysDictType>> dictTypes() { permissions.require("sys:dict:manage"); return Result.success(dictTypeMapper.selectList(new LambdaQueryWrapper<com.flowora.hr.modules.system.entity.SysDictType>().eq(com.flowora.hr.modules.system.entity.SysDictType::getIsDeleted, 0))); }
    @PostMapping("/api/admin/system/dicts") public Result<SysDictType> createDict(@RequestBody SysDictType type) { permissions.require("sys:dict:manage"); type.setEnabled(type.getEnabled() == null || type.getEnabled()); type.setIsDeleted(0); dictTypeMapper.insert(type); return Result.success(type); }
    @PutMapping("/api/admin/system/dicts/{id}") public Result<SysDictType> updateDict(@PathVariable Long id, @RequestBody SysDictType type) { permissions.require("sys:dict:manage"); type.setId(id); dictTypeMapper.updateById(type); return Result.success(type); }
    @PostMapping("/api/admin/system/dicts/{id}/items") public Result<SysDictItem> createDictItem(@PathVariable Long id, @RequestBody SysDictItem item) { permissions.require("sys:dict:manage"); item.setDictTypeId(id); item.setEnabled(item.getEnabled() == null || item.getEnabled()); item.setSortOrder(item.getSortOrder() == null ? 0 : item.getSortOrder()); item.setIsDeleted(0); dictItemMapper.insert(item); return Result.success(item); }
    @PutMapping("/api/admin/system/dict-items/{id}") public Result<SysDictItem> updateDictItem(@PathVariable Long id, @RequestBody SysDictItem item) { permissions.require("sys:dict:manage"); item.setId(id); dictItemMapper.updateById(item); return Result.success(item); }
    @GetMapping("/api/admin/system/audit-logs") public Result<List<SystemAuditLog>> auditLogs() { permissions.require("sys:audit:view"); return Result.success(auditMapper.selectList(new LambdaQueryWrapper<SystemAuditLog>().orderByDesc(SystemAuditLog::getCreateTime).last("LIMIT 200"))); }
    @GetMapping("/api/admin/system/login-logs") public Result<List<SysLoginLog>> loginLogs() { permissions.require("sys:login-log:view"); return Result.success(loginLogMapper.selectList(new LambdaQueryWrapper<SysLoginLog>().orderByDesc(SysLoginLog::getLoginTime).last("LIMIT 200"))); }
    @GetMapping("/api/admin/system/jobs") public Result<List<SysJob>> jobs() { permissions.require("sys:job:manage"); return Result.success(jobMapper.selectList(new LambdaQueryWrapper<SysJob>().eq(SysJob::getIsDeleted, 0))); }
    @PostMapping("/api/admin/system/jobs/{id}/trigger") public Result<Void> trigger(@PathVariable Long id) { permissions.require("sys:job:manage"); SysJob job = jobMapper.selectById(id); if (job == null || !Boolean.TRUE.equals(job.getEnabled())) throw new com.flowora.hr.common.exception.BusinessException(com.flowora.hr.common.exception.ErrorCodes.NOT_FOUND, "任务不存在或已停用"); jobs.trigger(job, "MANUAL"); return Result.success(null); }
    @PutMapping("/api/admin/system/jobs/{id}/enabled") public Result<Void> setJobEnabled(@PathVariable Long id, @RequestBody java.util.Map<String, Boolean> body) { permissions.require("sys:job:manage"); SysJob job=jobMapper.selectById(id); if(job==null) throw new com.flowora.hr.common.exception.BusinessException(com.flowora.hr.common.exception.ErrorCodes.NOT_FOUND,"任务不存在"); job.setEnabled(Boolean.TRUE.equals(body.get("enabled"))); jobMapper.updateById(job); return Result.success(null); }
    @GetMapping("/api/admin/system/job-logs") public Result<List<SysJobLog>> jobLogs() { permissions.require("sys:job:manage"); return Result.success(jobLogMapper.selectList(new LambdaQueryWrapper<SysJobLog>().orderByDesc(SysJobLog::getStartTime).last("LIMIT 200"))); }
}
