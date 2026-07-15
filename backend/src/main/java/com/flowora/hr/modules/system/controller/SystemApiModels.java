package com.flowora.hr.modules.system.controller;

import com.flowora.hr.modules.system.entity.*;
import java.time.LocalDateTime;

public final class SystemApiModels {
    private SystemApiModels() {}
    public record ConfigView(Long id,String configKey,String configValue,String configName,String configGroup,String valueType,Boolean editable,String remark) {}
    public record DictTypeRequest(String dictCode,String dictName,Boolean enabled,String remark) {}
    public record DictTypeView(Long id,String dictCode,String dictName,Boolean enabled,String remark) {}
    public record DictItemRequest(String itemLabel,String itemValue,Integer sortOrder,Boolean enabled,String remark) {}
    public record DictItemView(Long id,Long dictTypeId,String itemLabel,String itemValue,Integer sortOrder,Boolean enabled,String remark) {}
    public record AuditLogView(Long id,Long operatorUserId,String operatorName,String module,String operation,String businessType,Long businessId,String requestId,String requestMethod,String requestUri,String clientIp,String userAgent,String oldValue,String newValue,String operationStatus,String errorMessage,LocalDateTime createTime) {}
    public record LoginLogView(Long id,String employeeNo,String loginIp,String userAgent,String loginResult,String failReason,LocalDateTime loginTime) {}
    public record JobView(Long id,String jobCode,String jobName,String cronExpression,Boolean enabled,String remark) {}
    public record JobLogView(Long id,Long jobId,String jobCode,LocalDateTime startTime,LocalDateTime endTime,Integer durationMs,String executeStatus,String errorMessage,String triggerType) {}
    public record JobEnabledRequest(Boolean enabled) {}
    public static ConfigView config(SysConfig v){return new ConfigView(v.getId(),v.getConfigKey(),v.getConfigValue(),v.getConfigName(),v.getConfigGroup(),v.getValueType(),v.getEditable(),v.getRemark());}
    public static SysDictType dictType(DictTypeRequest v,Long id){SysDictType e=new SysDictType();e.setId(id);e.setDictCode(v.dictCode());e.setDictName(v.dictName());e.setEnabled(v.enabled());e.setRemark(v.remark());return e;}
    public static DictTypeView dictType(SysDictType v){return new DictTypeView(v.getId(),v.getDictCode(),v.getDictName(),v.getEnabled(),v.getRemark());}
    public static SysDictItem dictItem(DictItemRequest v,Long id,Long typeId){SysDictItem e=new SysDictItem();e.setId(id);e.setDictTypeId(typeId);e.setItemLabel(v.itemLabel());e.setItemValue(v.itemValue());e.setSortOrder(v.sortOrder());e.setEnabled(v.enabled());e.setRemark(v.remark());return e;}
    public static DictItemView dictItem(SysDictItem v){return new DictItemView(v.getId(),v.getDictTypeId(),v.getItemLabel(),v.getItemValue(),v.getSortOrder(),v.getEnabled(),v.getRemark());}
    public static AuditLogView audit(SystemAuditLog v){return new AuditLogView(v.getId(),v.getOperatorUserId(),v.getOperatorName(),v.getModule(),v.getOperation(),v.getBusinessType(),v.getBusinessId(),v.getRequestId(),v.getRequestMethod(),v.getRequestUri(),v.getClientIp(),v.getUserAgent(),v.getOldValue(),v.getNewValue(),v.getOperationStatus(),v.getErrorMessage(),v.getCreateTime());}
    public static LoginLogView login(SysLoginLog v){return new LoginLogView(v.getId(),v.getEmployeeNo(),v.getLoginIp(),v.getUserAgent(),v.getLoginResult(),v.getFailReason(),v.getLoginTime());}
    public static JobView job(SysJob v){return new JobView(v.getId(),v.getJobCode(),v.getJobName(),v.getCronExpression(),v.getEnabled(),v.getRemark());}
    public static JobLogView jobLog(SysJobLog v){return new JobLogView(v.getId(),v.getJobId(),v.getJobCode(),v.getStartTime(),v.getEndTime(),v.getDurationMs(),v.getExecuteStatus(),v.getErrorMessage(),v.getTriggerType());}
}
