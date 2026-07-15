package com.flowora.hr.modules.transfer.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;import com.flowora.hr.modules.transfer.entity.TransferProcess;import org.apache.ibatis.annotations.*;import java.time.LocalDate;import java.util.Set;
@Mapper public interface TransferProcessMapper extends BaseMapper<TransferProcess>{
 long countEffectiveDepartures(@Param("start")LocalDate start,@Param("end")LocalDate end,@Param("all")boolean all,@Param("departmentIds")Set<Long> departmentIds,@Param("employeeIds")Set<Long> employeeIds,@Param("filterDepartments")boolean filterDepartments,@Param("filterEmployees")boolean filterEmployees);
 @Select("SELECT * FROM transfer_process WHERE id=#{id} AND is_deleted=0 FOR UPDATE") TransferProcess selectForUpdate(@Param("id")Long id);
}
