package com.flowora.hr.modules.employee.controller;
import com.flowora.hr.common.result.*; import com.flowora.hr.modules.employee.dto.*; import com.flowora.hr.modules.employee.service.*;
import com.flowora.hr.modules.employee.vo.*; import jakarta.validation.Valid; import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor; import org.springframework.format.annotation.DateTimeFormat; import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated; import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate; import java.util.*;
@RestController @RequestMapping("/api/v1/employees") @RequiredArgsConstructor @Validated
public class EmployeeController {
 private final EmployeeQueryService queryService; private final EmployeeApplicationService applicationService; private final EmployeeIoService ioService;
 @GetMapping @PreAuthorize("hasAuthority('emp:detail:view')")
 public Result<EmployeePageVO> page(@RequestParam(required=false)String keyword,@RequestParam(required=false)List<Long> departmentIds,
  @RequestParam(required=false)List<Long> positionIds,@RequestParam(required=false)List<Integer> statuses,@RequestParam(required=false)List<String> jobLevels,
  @RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate hireDateStart,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate hireDateEnd,
  @RequestParam(defaultValue="1")@Min(1)long page,@RequestParam(defaultValue="20")@Min(1)@Max(200)long pageSize,
  @RequestParam(defaultValue="hireDate")String sortField,@RequestParam(defaultValue="DESC")String sortOrder){return Result.success(queryService.page(new EmployeeListQuery(keyword,departmentIds,positionIds,statuses,jobLevels,hireDateStart,hireDateEnd,page,pageSize,sortField,sortOrder.toUpperCase(Locale.ROOT))));}
 @GetMapping("/{id}") @PreAuthorize("hasAuthority('emp:detail:view')") public Result<EmployeeDetailVO> detail(@PathVariable Long id){return Result.success(queryService.detail(id));}
 @PutMapping("/{id}") @PreAuthorize("hasAuthority('emp:detail:edit')") public Result<UpdateEmployeeResult> update(@PathVariable Long id,@Valid @RequestBody UpdateEmployeeRequest request){return Result.success(applicationService.update(id,request));}
 @PutMapping("/{id}/phone") @PreAuthorize("hasAuthority('emp:detail:edit')") public Result<UpdateEmployeeResult> phone(@PathVariable Long id,@Valid @RequestBody UpdatePhoneRequest request){return Result.success(applicationService.updatePhone(id,request));}
 @GetMapping("/{id}/editable-fields") @PreAuthorize("hasAuthority('emp:detail:view')") public Result<FieldPermissionsVO> editable(@PathVariable Long id){return Result.success(queryService.editableFields(id));}
 @GetMapping("/{id}/change-logs") @PreAuthorize("hasAuthority('emp:detail:view')") public Result<PageResult<EmployeeQueryService.EmployeeChangeLogView>> logs(@PathVariable Long id,@RequestParam(defaultValue="1")@Min(1)long page,@RequestParam(defaultValue="20")@Min(1)@Max(200)long pageSize){return Result.success(queryService.changeLogs(id,page,pageSize));}
 @PostMapping(value="/import",consumes="multipart/form-data") @PreAuthorize("hasAuthority('emp:detail:import')") public Result<EmployeeTaskVO> importEmployees(@RequestPart("file")MultipartFile file,@RequestParam(defaultValue="INIT")String mode){return Result.success(ioService.createImport(file,mode));}
 @GetMapping("/import/{taskId}") @PreAuthorize("hasAuthority('emp:detail:import')") public Result<EmployeeTaskVO> importTask(@PathVariable String taskId){return Result.success(ioService.task(taskId,"IMPORT"));}
 @GetMapping("/import/{taskId}/failed-rows") @PreAuthorize("hasAuthority('emp:detail:import')") public Result<EmployeeTaskVO> failedRows(@PathVariable String taskId){return Result.success(ioService.task(taskId,"IMPORT"));}
 @PostMapping("/export") @PreAuthorize("hasAuthority('emp:detail:export')") public Result<EmployeeTaskVO> export(@RequestBody(required=false)EmployeeListQuery query){EmployeeListQuery q=query==null?new EmployeeListQuery(null,null,null,null,null,null,null,1,200,"hireDate","DESC"):query;return Result.success(ioService.createExport(q));}
 @GetMapping("/export/{taskId}") @PreAuthorize("hasAuthority('emp:detail:export')") public Result<EmployeeTaskVO> exportTask(@PathVariable String taskId){return Result.success(ioService.task(taskId,"EXPORT"));}
}
