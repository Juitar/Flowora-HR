package com.flowora.hr.modules.employee.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.flowora.hr.modules.employee.entity.Employee;
import com.flowora.hr.modules.employee.vo.EmployeeListItemVO;
import com.flowora.hr.modules.employee.vo.SalaryEmployeeCandidateVO;
import org.apache.ibatis.annotations.*;
import java.time.LocalDate;
import java.util.List;
@Mapper
public interface EmployeeMapper extends BaseMapper<Employee> {
 IPage<EmployeeListItemVO> selectEmployeePage(Page<EmployeeListItemVO> page, @Param("keyword") String keyword,
  @Param("departmentIds") List<Long> departmentIds, @Param("positionIds") List<Long> positionIds,
  @Param("statuses") List<Integer> statuses, @Param("jobLevels") List<String> jobLevels,
  @Param("hireDateStart") LocalDate hireDateStart, @Param("hireDateEnd") LocalDate hireDateEnd,
  @Param("sortField") String sortField, @Param("sortOrder") String sortOrder,@Param("selfEmployeeId") Long selfEmployeeId);
 IPage<SalaryEmployeeCandidateVO> selectSalaryEmployeeCandidates(Page<SalaryEmployeeCandidateVO> page,
  @Param("keyword") String keyword, @Param("departmentIds") List<Long> departmentIds);
}
