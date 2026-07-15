package com.flowora.hr.modules.employee.dto;
import java.time.LocalDate; import java.util.List;
public record EmployeeListQuery(String keyword,List<Long> departmentIds,List<Long> positionIds,List<Integer> statuses,
 List<String> jobLevels,LocalDate hireDateStart,LocalDate hireDateEnd,long page,long pageSize,String sortField,String sortOrder) {}
