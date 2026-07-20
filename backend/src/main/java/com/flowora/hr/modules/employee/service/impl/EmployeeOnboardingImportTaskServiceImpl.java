package com.flowora.hr.modules.employee.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.employee.constant.EmployeeErrorCode;
import com.flowora.hr.modules.employee.entity.EmployeeIoTask;
import com.flowora.hr.modules.employee.mapper.EmployeeIoTaskMapper;
import com.flowora.hr.modules.employee.service.EmployeeOnboardingImportTaskService;
import com.flowora.hr.modules.employee.vo.EmployeeTaskVO;
import com.flowora.hr.modules.file.dto.StoreGeneratedFileCommand;
import com.flowora.hr.modules.file.service.FileIntegrationApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.util.Locale;
import java.util.UUID;

@Service @RequiredArgsConstructor
public class EmployeeOnboardingImportTaskServiceImpl implements EmployeeOnboardingImportTaskService {
 private static final String XLSX_CONTENT_TYPE="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
 private final EmployeeIoTaskMapper tasks; private final FileIntegrationApplicationService files;
 @Transactional public Handle create(MultipartFile file,Long operator){if(file==null||file.isEmpty()||file.getOriginalFilename()==null||!file.getOriginalFilename().toLowerCase(Locale.ROOT).endsWith(".xlsx"))throw new BusinessException(EmployeeErrorCode.IMPORT_FORMAT_INVALID,"请上传 .xlsx 格式的批量入职模板");try{EmployeeIoTask task=new EmployeeIoTask();task.setTaskId("onboard_"+UUID.randomUUID());task.setRequestId(UUID.randomUUID().toString());task.setTaskType("ONBOARD_IMPORT");task.setMode("DRAFT");task.setStatus("PENDING");task.setOperatorId(operator);task.setTotalCount(0);task.setSuccessCount(0);task.setFailureCount(0);tasks.insert(task);task.setSourceAttachmentId(store(file.getOriginalFilename(),file.getBytes(),"ONBOARD_IMPORT_SOURCE",task.getId(),operator,task.getRequestId()+"-source"));tasks.updateById(task);return new Handle(task.getId(),task.getTaskId(),task.getRequestId(),operator);}catch(BusinessException e){throw e;}catch(Exception e){throw new BusinessException(EmployeeErrorCode.IMPORT_FAILURE,"批量入职任务创建失败");}}
 public EmployeeTaskVO task(String taskId,Long operator,boolean all){EmployeeIoTask task=tasks.selectOne(new LambdaQueryWrapper<EmployeeIoTask>().eq(EmployeeIoTask::getTaskId,taskId).eq(EmployeeIoTask::getTaskType,"ONBOARD_IMPORT"));if(task==null)throw new BusinessException(EmployeeErrorCode.NOT_FOUND,"批量入职任务不存在");if(!all&&!task.getOperatorId().equals(operator))throw new BusinessException(EmployeeErrorCode.ACCESS_FORBIDDEN,"无权查看该批量入职任务");return view(task);}
 public boolean isOwnedBy(Long taskId,Long operatorId){if(taskId==null||operatorId==null)return false;EmployeeIoTask task=tasks.selectById(taskId);return task!=null&&"ONBOARD_IMPORT".equals(task.getTaskType())&&operatorId.equals(task.getOperatorId());}
 @Transactional public void complete(Handle h,int total,int success,int failure,byte[] result,String failureSummary){EmployeeIoTask task=tasks.selectById(h.id());task.setTotalCount(total);task.setSuccessCount(success);task.setFailureCount(failure);boolean allFailed=total>0&&success==0&&failure>0;task.setStatus(allFailed?"FAILED":"SUCCESS");task.setErrorSummary(failure>0?summary(failureSummary,allFailed?"所有数据行均未创建":"部分数据行未创建"):null);if(result!=null)task.setResultAttachmentId(store(h.taskId()+"_result.xlsx",result,"ONBOARD_IMPORT_RESULT",task.getId(),h.operatorId(),h.requestId()+"-result"));tasks.updateById(task);}
 @Transactional public void fail(Handle h,String message){EmployeeIoTask task=tasks.selectById(h.id());task.setStatus("FAILED");task.setErrorSummary(message==null?"批量入职处理失败":message.substring(0,Math.min(512,message.length())));tasks.updateById(task);}
 private Long store(String fileName,byte[] content,String businessType,Long businessId,Long operatorId,String requestId){return files.storeGeneratedFile(new StoreGeneratedFileCommand(fileName,XLSX_CONTENT_TYPE,content,businessType,businessId,operatorId,requestId));}
 private String summary(String value,String fallback){String text=value==null||value.isBlank()?fallback:value;return text.substring(0,Math.min(512,text.length()));}
 private EmployeeTaskVO view(EmployeeIoTask t){return new EmployeeTaskVO(t.getTaskId(),t.getStatus(),t.getTotalCount()==null?0:t.getTotalCount(),t.getSuccessCount()==null?0:t.getSuccessCount(),t.getFailureCount()==null?0:t.getFailureCount(),t.getResultAttachmentId(),null,t.getErrorSummary());}
}
