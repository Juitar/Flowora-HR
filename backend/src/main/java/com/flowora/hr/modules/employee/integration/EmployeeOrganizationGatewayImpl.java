package com.flowora.hr.modules.employee.integration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper; import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.constant.EmployeeErrorCode; import com.flowora.hr.modules.employee.entity.*;
import com.flowora.hr.modules.employee.mapper.*; import com.flowora.hr.modules.employee.service.EmployeeQueryService;
import com.flowora.hr.modules.organization.integration.*; import lombok.RequiredArgsConstructor; import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional; import java.time.*; import java.util.*;
@Component @RequiredArgsConstructor
public class EmployeeOrganizationGatewayImpl implements EmployeeOrganizationGateway {
 private final EmployeeQueryService queryService; private final EmployeeMapper employeeMapper; private final EmployeeWorkInfoMapper workMapper;
 public Map<Long,EmployeeSummary> batchSummaries(Collection<Long> ids,LocalDateTime at){return queryService.batchSummaries(ids,at);}
 public void validateActiveManager(Long id,LocalDateTime at){Employee e=employeeMapper.selectById(id);if(e==null||e.getStatus()==4)throw new BusinessException(EmployeeErrorCode.NOT_FOUND,"有效主管不存在");}
 public long countActivePositionReferences(Long positionId){return workMapper.selectCount(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getPositionId,positionId));}
 @Transactional public int reassignDepartmentForMerge(Long source,Long target,Collection<Long> employeeIds,LocalDateTime at,String requestId){if(employeeIds.isEmpty())return 0;List<EmployeeWorkInfo> rows=workMapper.selectList(new LambdaQueryWrapper<EmployeeWorkInfo>().eq(EmployeeWorkInfo::getDepartmentId,source).in(EmployeeWorkInfo::getEmployeeId,employeeIds));for(EmployeeWorkInfo row:rows){row.setDepartmentId(target);workMapper.updateById(row);}return rows.size();}
}
