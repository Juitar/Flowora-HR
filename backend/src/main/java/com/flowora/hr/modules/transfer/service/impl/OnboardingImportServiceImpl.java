package com.flowora.hr.modules.transfer.service.impl;

import com.flowora.hr.modules.employee.service.EmployeeOnboardingImportTaskService;
import com.flowora.hr.modules.employee.vo.EmployeeTaskVO;
import com.flowora.hr.modules.transfer.dto.CreateOnboardingRequest;
import com.flowora.hr.modules.transfer.integration.TransferActorProvider;
import com.flowora.hr.modules.transfer.service.OnboardingImportService;
import com.flowora.hr.modules.transfer.service.TransferApplicationService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service @RequiredArgsConstructor
public class OnboardingImportServiceImpl implements OnboardingImportService {
 private static final List<String> HEADERS=List.of("name","gender","phone","email","idCard","hireDate","departmentId","positionId","jobLevel","hireType","contractType","probationRatio","salaryAccountId","baseSalary");
 private final EmployeeOnboardingImportTaskService tasks; private final TransferApplicationService transfers; private final TransferActorProvider actor;
 public EmployeeTaskVO create(MultipartFile file){var handle=tasks.create(file,actor.userId());int total=0,success=0;List<String[]> results=new ArrayList<>();try(Workbook workbook=WorkbookFactory.create(new ByteArrayInputStream(file.getBytes()))){Sheet sheet=workbook.getSheetAt(0);Map<String,Integer> columns=headers(sheet.getRow(0));for(String header:HEADERS)if(!columns.containsKey(header))throw new IllegalArgumentException("Missing column: "+header);DataFormatter formatter=new DataFormatter();for(int i=1;i<=sheet.getLastRowNum();i++){Row row=sheet.getRow(i);if(row==null)continue;total++;try{CreateOnboardingRequest request=request(row,columns,formatter,handle.requestId()+"-"+i);var created=transfers.createOnboarding(request);success++;results.add(new String[]{String.valueOf(i+1),"CREATED",String.valueOf(created.processId()),""});}catch(Exception e){results.add(new String[]{String.valueOf(i+1),"NOT_CREATED", "",message(e)});}}tasks.complete(handle,total,success,total-success,resultWorkbook(results));return tasks.task(handle.taskId(),actor.userId(),false);}catch(Exception e){tasks.fail(handle,message(e));throw new IllegalArgumentException("Onboarding import failed: "+message(e),e);}}
 public EmployeeTaskVO task(String taskId){return tasks.task(taskId,actor.userId(),actor.hasAuthority("emp-flow:transfer:view"));}
 private CreateOnboardingRequest request(Row row,Map<String,Integer> c,DataFormatter f,String requestId){List<String> missing=HEADERS.stream().filter(key->text(row,c,f,key)==null).toList();if(!missing.isEmpty())throw new IllegalArgumentException("缺少必填字段: "+String.join(",",missing));return new CreateOnboardingRequest(text(row,c,f,"name"),integer(row,c,f,"gender"),text(row,c,f,"phone"),text(row,c,f,"email"),text(row,c,f,"idCard"),LocalDate.parse(text(row,c,f,"hireDate")),lng(row,c,f,"departmentId"),lng(row,c,f,"positionId"),text(row,c,f,"jobLevel"),integer(row,c,f,"hireType"),3,decimal(row,c,f,"probationRatio"),null,integer(row,c,f,"contractType"),null,lng(row,c,f,"salaryAccountId"),decimal(row,c,f,"baseSalary"),BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,null,null,null,List.of(),"批量导入入职草稿",requestId);}
 private Map<String,Integer> headers(Row row){Map<String,Integer> result=new HashMap<>();if(row!=null)for(Cell cell:row)result.put(cell.getStringCellValue().trim(),cell.getColumnIndex());return result;}private String text(Row row,Map<String,Integer> columns,DataFormatter formatter,String key){Cell cell=row.getCell(columns.get(key));String value=cell==null?"":formatter.formatCellValue(cell).trim();return value.isEmpty()?null:value;}private Integer integer(Row r,Map<String,Integer> c,DataFormatter f,String k){return Integer.valueOf(text(r,c,f,k));}private Long lng(Row r,Map<String,Integer> c,DataFormatter f,String k){return new BigDecimal(text(r,c,f,k)).longValueExact();}private BigDecimal decimal(Row r,Map<String,Integer> c,DataFormatter f,String k){return new BigDecimal(text(r,c,f,k));}
 private byte[] resultWorkbook(List<String[]> rows)throws IOException{try(Workbook workbook=new XSSFWorkbook();ByteArrayOutputStream output=new ByteArrayOutputStream()){Sheet sheet=workbook.createSheet("result");String[] headers={"row","status","processId","message"};Row head=sheet.createRow(0);for(int i=0;i<headers.length;i++)head.createCell(i).setCellValue(headers[i]);for(int i=0;i<rows.size();i++){Row row=sheet.createRow(i+1);for(int j=0;j<rows.get(i).length;j++)row.createCell(j).setCellValue(rows.get(i)[j]);}workbook.write(output);return output.toByteArray();}}
 private String message(Exception e){String value=e.getMessage()==null?"处理失败":e.getMessage();return value.substring(0,Math.min(500,value.length()));}
}
