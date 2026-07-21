package com.flowora.hr.modules.employee.integration;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.constant.EmployeeErrorCode;
import com.flowora.hr.modules.employee.entity.Employee;
import com.flowora.hr.modules.employee.entity.EmployeeChangeLog;
import com.flowora.hr.modules.employee.entity.EmployeeCommandRecord;
import com.flowora.hr.modules.employee.entity.EmployeeWorkHistory;
import com.flowora.hr.modules.employee.entity.EmployeeWorkInfo;
import com.flowora.hr.modules.employee.mapper.EmployeeChangeLogMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeCommandRecordMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeWorkHistoryMapper;
import com.flowora.hr.modules.employee.mapper.EmployeeWorkInfoMapper;
import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.organization.integration.EmployeeOrganizationGateway;
import com.flowora.hr.modules.organization.integration.DepartmentEmployeeMember;
import com.flowora.hr.modules.organization.integration.EmployeeSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component @RequiredArgsConstructor
public class EmployeeOrganizationGatewayImpl implements EmployeeOrganizationGateway {
 private static final String MERGE_CHANGE_TYPE = "DEPARTMENT_MERGE";
 private final EmployeeQueryService queryService;
 private final EmployeeMapper employeeMapper;
 private final EmployeeWorkInfoMapper workMapper;
 private final EmployeeWorkHistoryMapper workHistoryMapper;
 private final EmployeeChangeLogMapper changeLogMapper;
 private final EmployeeCommandRecordMapper commandRecordMapper;
 private final ObjectMapper objectMapper;
 public List<DepartmentEmployeeMember> activeDepartmentMembers(Long departmentId,LocalDateTime at){return workMapper.selectList(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getDepartmentId,departmentId)).stream().map(work->{Employee employee=employeeMapper.selectById(work.getEmployeeId());if(employee==null||employee.getStatus()==4)return null;EmployeeSummary summary=queryService.batchSummaries(List.of(employee.getId()),at).get(employee.getId());return summary==null?null:new DepartmentEmployeeMember(summary.employeeId(),summary.employeeNo(),summary.name(),summary.departmentId(),summary.positionId(),summary.positionName(),summary.jobLevel());}).filter(Objects::nonNull).toList();}
 public void validateActiveDepartmentMember(Long employeeId,Long departmentId,LocalDateTime at){Employee employee=employeeMapper.selectById(employeeId);EmployeeWorkInfo work=workMapper.selectOne(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getEmployeeId,employeeId));if(employee==null||employee.getStatus()==4||work==null||!Objects.equals(work.getDepartmentId(),departmentId))throw new BusinessException(EmployeeErrorCode.NOT_FOUND,"Department manager must be an active employee in the department");}
 public Map<Long,EmployeeSummary> batchSummaries(Collection<Long> ids,LocalDateTime at){return queryService.batchSummaries(ids,at);}
 public void validateActiveManager(Long id,LocalDateTime at){Employee e=employeeMapper.selectById(id);if(e==null||e.getStatus()==4)throw new BusinessException(EmployeeErrorCode.NOT_FOUND,"有效主管不存在");}
 public long countActivePositionReferences(Long positionId){return workMapper.selectCount(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getPositionId,positionId));}
 @Transactional(propagation = Propagation.REQUIRED)
 public int reassignDepartmentForMerge(Long source,Long target,Collection<Long> employeeIds,LocalDateTime at,String requestId){
  return reassignDepartmentForMergeInternal(source,target,employeeIds,null,at,requestId);
 }
 @Override
 @Transactional(propagation = Propagation.REQUIRED)
 public int reassignDepartmentForMerge(Long source,Long target,Map<Long,Long> employeePositionMappings,LocalDateTime at,String requestId){
  return reassignDepartmentForMergeInternal(source,target,employeePositionMappings.keySet(),employeePositionMappings,at,requestId);
 }
 private int reassignDepartmentForMergeInternal(Long source,Long target,Collection<Long> employeeIds,Map<Long,Long> employeePositionMappings,LocalDateTime at,String requestId){
  if(employeeIds.isEmpty())return 0;
  EmployeeCommandRecord replay=commandRecordMapper.selectOne(new LambdaQueryWrapper<EmployeeCommandRecord>()
   .eq(EmployeeCommandRecord::getRequestId,requestId));
  if(replay!=null&&"SUCCESS".equals(replay.getStatus()))return replayCount(replay,source,target,employeeIds);

  Set<Long> uniqueIds=new LinkedHashSet<>(employeeIds);
  List<EmployeeWorkInfo> rows=workMapper.selectList(new LambdaQueryWrapper<EmployeeWorkInfo>()
   .eq(EmployeeWorkInfo::getDepartmentId,source).in(EmployeeWorkInfo::getEmployeeId,uniqueIds));
  if(rows.size()!=uniqueIds.size())throw new BusinessException(EmployeeErrorCode.VERSION_CONFLICT,
   "员工当前归属已变化，无法完成部门合并");
   for(EmployeeWorkInfo row:rows){
    Long targetPositionId=employeePositionMappings==null?row.getPositionId():employeePositionMappings.get(row.getEmployeeId());
    if(targetPositionId==null)throw new BusinessException(EmployeeErrorCode.VERSION_CONFLICT,"Target position is required for department merge");
   EmployeeWorkHistory history=new EmployeeWorkHistory();
   history.setEmployeeId(row.getEmployeeId());history.setOldDeptId(source);history.setNewDeptId(target);
    history.setOldPositionId(row.getPositionId());history.setNewPositionId(targetPositionId);
   history.setOldJobLevel(row.getJobLevel());history.setNewJobLevel(row.getJobLevel());
   history.setOldReportId(row.getDirectReportId());history.setNewReportId(row.getDirectReportId());
   history.setChangeType(MERGE_CHANGE_TYPE);history.setChangeReason("DEPARTMENT_MERGE");
   history.setEffectiveDate(at.toLocalDate());history.setOperatorId(0L);workHistoryMapper.insert(history);
   EmployeeChangeLog change=new EmployeeChangeLog();
   change.setEmployeeId(row.getEmployeeId());change.setFieldName("departmentId");change.setFieldDesc("所属部门");
   change.setOldValue(String.valueOf(source));change.setNewValue(String.valueOf(target));
   change.setChangeType(MERGE_CHANGE_TYPE);change.setOperatorId(0L);change.setRemark(requestId);changeLogMapper.insert(change);
    if(!Objects.equals(row.getPositionId(),targetPositionId)){
     EmployeeChangeLog positionChange=new EmployeeChangeLog();
     positionChange.setEmployeeId(row.getEmployeeId());positionChange.setFieldName("positionId");positionChange.setFieldDesc("Position");
     positionChange.setOldValue(String.valueOf(row.getPositionId()));positionChange.setNewValue(String.valueOf(targetPositionId));
     positionChange.setChangeType(MERGE_CHANGE_TYPE);positionChange.setOperatorId(0L);positionChange.setRemark(requestId);changeLogMapper.insert(positionChange);
    }
    row.setDepartmentId(target);row.setPositionId(targetPositionId);if(workMapper.updateById(row)!=1)throw new BusinessException(EmployeeErrorCode.VERSION_CONFLICT,
     "员工工作信息已变化，无法完成部门合并");
  }
  long verified=workMapper.selectCount(new LambdaQueryWrapper<EmployeeWorkInfo>()
   .eq(EmployeeWorkInfo::getDepartmentId,target).in(EmployeeWorkInfo::getEmployeeId,uniqueIds));
  if(verified!=uniqueIds.size())throw new BusinessException(EmployeeErrorCode.VERSION_CONFLICT,
   "员工部门归属校验失败，部门合并已回滚");
  EmployeeCommandRecord command=new EmployeeCommandRecord();
  command.setRequestId(requestId);command.setCommandType("DEPARTMENT_MERGE");command.setChangeType(MERGE_CHANGE_TYPE);
  command.setStatus("SUCCESS");command.setResultJson(writeResult(rows.size(),source,target,uniqueIds));commandRecordMapper.insert(command);
  return rows.size();
 }
 private int replayCount(EmployeeCommandRecord command,Long source,Long target,Collection<Long> employeeIds){try{var payload=objectMapper.readTree(command.getResultJson());Set<Long> requested=new LinkedHashSet<>(employeeIds);Set<Long> recorded=new LinkedHashSet<>();payload.path("employeeIds").forEach(id->recorded.add(id.asLong()));if(!Objects.equals(payload.path("sourceDepartmentId").asLong(),source)||!Objects.equals(payload.path("targetDepartmentId").asLong(),target)||!recorded.equals(requested))throw new BusinessException(EmployeeErrorCode.VERSION_CONFLICT,"部门合并重复请求与首次处理内容不一致");long verified=workMapper.selectCount(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getDepartmentId,target).in(EmployeeWorkInfo::getEmployeeId,requested));if(verified!=requested.size())throw new BusinessException(EmployeeErrorCode.VERSION_CONFLICT,"部门合并历史结果与员工当前归属不一致");return payload.path("migrated").asInt();}catch(BusinessException ex){throw ex;}catch(Exception ex){throw new IllegalStateException("无法读取部门合并幂等结果",ex);}}
 private String writeResult(int count,Long source,Long target,Collection<Long> employeeIds){try{return objectMapper.writeValueAsString(Map.of("migrated",count,"sourceDepartmentId",source,"targetDepartmentId",target,"employeeIds",new LinkedHashSet<>(employeeIds)));}catch(Exception ex){throw new IllegalStateException("无法记录部门合并幂等结果",ex);}}
}
