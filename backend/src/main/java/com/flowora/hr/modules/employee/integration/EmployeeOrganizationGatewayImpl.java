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
 public Map<Long,EmployeeSummary> batchSummaries(Collection<Long> ids,LocalDateTime at){return queryService.batchSummaries(ids,at);}
 public void validateActiveManager(Long id,LocalDateTime at){Employee e=employeeMapper.selectById(id);if(e==null||e.getStatus()==4)throw new BusinessException(EmployeeErrorCode.NOT_FOUND,"有效主管不存在");}
 public long countActivePositionReferences(Long positionId){return workMapper.selectCount(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getPositionId,positionId));}
 @Transactional(propagation = Propagation.REQUIRED)
 public int reassignDepartmentForMerge(Long source,Long target,Collection<Long> employeeIds,LocalDateTime at,String requestId){
  if(employeeIds.isEmpty())return 0;
  EmployeeCommandRecord replay=commandRecordMapper.selectOne(new LambdaQueryWrapper<EmployeeCommandRecord>()
   .eq(EmployeeCommandRecord::getRequestId,requestId));
  if(replay!=null&&"SUCCESS".equals(replay.getStatus()))return replayCount(replay);

  Set<Long> uniqueIds=new LinkedHashSet<>(employeeIds);
  List<EmployeeWorkInfo> rows=workMapper.selectList(new LambdaQueryWrapper<EmployeeWorkInfo>()
   .eq(EmployeeWorkInfo::getDepartmentId,source).in(EmployeeWorkInfo::getEmployeeId,uniqueIds));
  if(rows.size()!=uniqueIds.size())throw new BusinessException(EmployeeErrorCode.VERSION_CONFLICT,
   "员工当前归属已变化，无法完成部门合并");
  for(EmployeeWorkInfo row:rows){
   EmployeeWorkHistory history=new EmployeeWorkHistory();
   history.setEmployeeId(row.getEmployeeId());history.setOldDeptId(source);history.setNewDeptId(target);
   history.setOldPositionId(row.getPositionId());history.setNewPositionId(row.getPositionId());
   history.setOldJobLevel(row.getJobLevel());history.setNewJobLevel(row.getJobLevel());
   history.setOldReportId(row.getDirectReportId());history.setNewReportId(row.getDirectReportId());
   history.setChangeType(MERGE_CHANGE_TYPE);history.setChangeReason("DEPARTMENT_MERGE");
   history.setEffectiveDate(at.toLocalDate());history.setOperatorId(0L);workHistoryMapper.insert(history);
   EmployeeChangeLog change=new EmployeeChangeLog();
   change.setEmployeeId(row.getEmployeeId());change.setFieldName("departmentId");change.setFieldDesc("所属部门");
   change.setOldValue(String.valueOf(source));change.setNewValue(String.valueOf(target));
   change.setChangeType(MERGE_CHANGE_TYPE);change.setOperatorId(0L);change.setRemark(requestId);changeLogMapper.insert(change);
   row.setDepartmentId(target);if(workMapper.updateById(row)!=1)throw new BusinessException(EmployeeErrorCode.VERSION_CONFLICT,
    "员工工作信息已变化，无法完成部门合并");
  }
  EmployeeCommandRecord command=new EmployeeCommandRecord();
  command.setRequestId(requestId);command.setCommandType("DEPARTMENT_MERGE");command.setChangeType(MERGE_CHANGE_TYPE);
  command.setStatus("SUCCESS");command.setResultJson(writeCount(rows.size()));commandRecordMapper.insert(command);
  return rows.size();
 }
 private int replayCount(EmployeeCommandRecord command){try{return objectMapper.readTree(command.getResultJson()).path("migrated").asInt();}catch(Exception ex){throw new IllegalStateException("无法读取部门合并幂等结果",ex);}}
 private String writeCount(int count){try{return objectMapper.writeValueAsString(Map.of("migrated",count));}catch(Exception ex){throw new IllegalStateException("无法记录部门合并幂等结果",ex);}}
}
