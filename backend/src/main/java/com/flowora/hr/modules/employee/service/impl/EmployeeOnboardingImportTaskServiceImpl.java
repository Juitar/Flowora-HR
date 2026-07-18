package com.flowora.hr.modules.employee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.constant.EmployeeErrorCode;
import com.flowora.hr.modules.employee.entity.EmployeeIoTask;
import com.flowora.hr.modules.employee.integration.EmployeeExternalGateway;
import com.flowora.hr.modules.employee.mapper.EmployeeIoTaskMapper;
import com.flowora.hr.modules.employee.service.EmployeeOnboardingImportTaskService;
import com.flowora.hr.modules.employee.vo.EmployeeTaskVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.Locale;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class EmployeeOnboardingImportTaskServiceImpl implements EmployeeOnboardingImportTaskService {
 private final EmployeeIoTaskMapper tasks; private final EmployeeExternalGateway files;
 @Transactional public Handle create(MultipartFile file,Long operator){if(file==null||file.isEmpty()||file.getOriginalFilename()==null||!file.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".xlsx"))throw new BusinessException(EmployeeErrorCode.IMPORT_FORMAT_INVALID,"请上传 .xlsx 格式的批量入职模板");try{EmployeeIoTask task=new EmployeeIoTask();task.setTaskId("onboard_"+UUID.randomUUID());task.setRequestId(UUID.randomUUID().toString());task.setTaskType("ONBOARD_IMPORT");task.setMode("DRAFT");task.setStatus("PENDING");task.setOperatorId(operator);task.setTotalCount(0);task.setSuccessCount(0);task.setFailureCount(0);tasks.insert(task);task.setSourceAttachmentId(files.storeImportSource(file.getOriginalFilename(),file.getBytes(),task.getId(),operator,task.getRequestId()+"-source"));tasks.updateById(task);return new Handle(task.getId(),task.getTaskId(),task.getRequestId(),operator);}catch(BusinessException e){throw e;}catch(Exception e){throw new BusinessException(EmployeeErrorCode.IMPORT_FAILURE,"批量入职任务创建失败");}}
 public EmployeeTaskVO task(String taskId,Long operator,boolean all){EmployeeIoTask task=tasks.selectOne(new LambdaQueryWrapper<EmployeeIoTask>().eq(EmployeeIoTask::getTaskId,taskId).eq(EmployeeIoTask::getTaskType,"ONBOARD_IMPORT"));if(task==null)throw new BusinessException(EmployeeErrorCode.NOT_FOUND,"批量入职任务不存在");if(!all&&!task.getOperatorId().equals(operator))throw new BusinessException(EmployeeErrorCode.ACCESS_FORBIDDEN,"无权查看该批量入职任务");return view(task);}
 @Transactional public void complete(Handle h,int total,int success,int failure,byte[] result){EmployeeIoTask task=tasks.selectById(h.id());task.setTotalCount(total);task.setSuccessCount(success);task.setFailureCount(failure);task.setStatus("SUCCESS");if(result!=null)task.setResultAttachmentId(files.storeResult(h.taskId()+"_result.xlsx",result,task.getId(),h.operatorId(),h.requestId()+"-result","ONBOARD_IMPORT_RESULT"));tasks.updateById(task);}
 @Transactional public void fail(Handle h,String message){EmployeeIoTask task=tasks.selectById(h.id());task.setStatus("FAILED");task.setErrorSummary(message==null?"批量入职处理失败":message.substring(0,Math.min(512,message.length())));tasks.updateById(task);}
 private EmployeeTaskVO view(EmployeeIoTask t){return new EmployeeTaskVO(t.getTaskId(),t.getStatus(),t.getTotalCount()==null?0:t.getTotalCount(),t.getSuccessCount()==null?0:t.getSuccessCount(),t.getFailureCount()==null?0:t.getFailureCount(),t.getResultAttachmentId(),null,t.getErrorSummary());}
}
