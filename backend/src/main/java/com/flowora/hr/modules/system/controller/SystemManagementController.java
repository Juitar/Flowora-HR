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
import com.flowora.hr.modules.system.mapper.SystemLoginLogMapper;
import com.flowora.hr.modules.system.mapper.SysDictTypeMapper;
import com.flowora.hr.modules.system.mapper.SysDictItemMapper;
import com.flowora.hr.modules.system.mapper.SystemAuditLogMapper;
import com.flowora.hr.modules.system.service.DictionaryQueryService;
import com.flowora.hr.modules.system.service.SystemConfigService;
import com.flowora.hr.modules.system.service.SystemJobService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List; import static com.flowora.hr.modules.system.controller.SystemApiModels.*;

@RestController @RequiredArgsConstructor
public class SystemManagementController {
    private final SystemConfigService configs; private final DictionaryQueryService dictionaries; private final SystemAuditLogMapper auditMapper;
    private final SysJobMapper jobMapper; private final SysJobLogMapper jobLogMapper; private final SystemLoginLogMapper loginLogMapper; private final SysDictTypeMapper dictTypeMapper; private final SysDictItemMapper dictItemMapper; private final SystemJobService jobs; private final PermissionGuard permissions;
    @GetMapping("/api/admin/system/configs") public Result<List<ConfigView>> configs() { permissions.require("sys:param:manage"); return Result.success(configs.list().stream().map(SystemApiModels::config).toList()); }
    @PutMapping("/api/admin/system/configs/{id}") public Result<ConfigView> updateConfig(@PathVariable Long id, @RequestBody @NotBlank String value) { permissions.require("sys:param:manage"); return Result.success(config(configs.update(id, value))); }
    @GetMapping("/api/system/dicts/{dictCode}") public Result<List<DictItemView>> dictionary(@PathVariable String dictCode) { return Result.success(dictionaries.enabledItems(dictCode).stream().map(SystemApiModels::dictItem).toList()); }
    @GetMapping("/api/admin/system/dicts") public Result<List<DictTypeView>> dictTypes() { permissions.require("sys:dict:manage"); return Result.success(dictTypeMapper.selectList(new LambdaQueryWrapper<SysDictType>().eq(SysDictType::getIsDeleted, 0)).stream().map(SystemApiModels::dictType).toList()); }
    @PostMapping("/api/admin/system/dicts") public Result<DictTypeView> createDict(@RequestBody DictTypeRequest request) { permissions.require("sys:dict:manage"); SysDictType type=dictType(request,null);type.setEnabled(type.getEnabled()==null||type.getEnabled());type.setIsDeleted(0);dictTypeMapper.insert(type);return Result.success(dictType(type)); }
    @PutMapping("/api/admin/system/dicts/{id}") public Result<DictTypeView> updateDict(@PathVariable Long id, @RequestBody DictTypeRequest request) { permissions.require("sys:dict:manage"); SysDictType type=dictType(request,id);dictTypeMapper.updateById(type);return Result.success(dictType(type)); }
    @PostMapping("/api/admin/system/dicts/{id}/items") public Result<DictItemView> createDictItem(@PathVariable Long id, @RequestBody DictItemRequest request) { permissions.require("sys:dict:manage"); SysDictItem item=dictItem(request,null,id);item.setEnabled(item.getEnabled()==null||item.getEnabled());item.setSortOrder(item.getSortOrder()==null?0:item.getSortOrder());item.setIsDeleted(0);dictItemMapper.insert(item);return Result.success(dictItem(item)); }
    @PutMapping("/api/admin/system/dict-items/{id}") public Result<DictItemView> updateDictItem(@PathVariable Long id, @RequestBody DictItemRequest request) { permissions.require("sys:dict:manage"); SysDictItem item=dictItem(request,id,null);dictItemMapper.updateById(item);return Result.success(dictItem(item)); }
    @GetMapping("/api/admin/system/audit-logs") public Result<List<AuditLogView>> auditLogs() { permissions.require("sys:audit:view"); return Result.success(auditMapper.selectList(new LambdaQueryWrapper<SystemAuditLog>().orderByDesc(SystemAuditLog::getCreateTime).last("LIMIT 200")).stream().map(SystemApiModels::audit).toList()); }
    @GetMapping("/api/admin/system/login-logs") public Result<List<LoginLogView>> loginLogs() { permissions.require("sys:login-log:view"); return Result.success(loginLogMapper.selectList(new LambdaQueryWrapper<SysLoginLog>().orderByDesc(SysLoginLog::getLoginTime).last("LIMIT 200")).stream().map(SystemApiModels::login).toList()); }
    @GetMapping("/api/admin/system/jobs") public Result<List<JobView>> jobs() { permissions.require("sys:job:manage"); return Result.success(jobMapper.selectList(new LambdaQueryWrapper<SysJob>().eq(SysJob::getIsDeleted, 0)).stream().map(SystemApiModels::job).toList()); }
    @PostMapping("/api/admin/system/jobs/{id}/trigger") public Result<Void> trigger(@PathVariable Long id) { permissions.require("sys:job:manage"); SysJob job = jobMapper.selectById(id); if (job == null || !Boolean.TRUE.equals(job.getEnabled())) throw new com.flowora.hr.common.exception.BusinessException(com.flowora.hr.common.exception.ErrorCodes.NOT_FOUND, "任务不存在或已停用"); jobs.trigger(job, "MANUAL"); return Result.success(null); }
    @PutMapping("/api/admin/system/jobs/{id}/enabled") public Result<Void> setJobEnabled(@PathVariable Long id, @RequestBody JobEnabledRequest body) { permissions.require("sys:job:manage"); SysJob job=jobMapper.selectById(id); if(job==null) throw new com.flowora.hr.common.exception.BusinessException(com.flowora.hr.common.exception.ErrorCodes.NOT_FOUND,"任务不存在"); job.setEnabled(Boolean.TRUE.equals(body.enabled())); jobMapper.updateById(job); return Result.success(null); }
    @GetMapping("/api/admin/system/job-logs") public Result<List<JobLogView>> jobLogs() { permissions.require("sys:job:manage"); return Result.success(jobLogMapper.selectList(new LambdaQueryWrapper<SysJobLog>().orderByDesc(SysJobLog::getStartTime).last("LIMIT 200")).stream().map(SystemApiModels::jobLog).toList()); }
}
