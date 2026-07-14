package com.flowora.hr.modules.organization.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.flowora.hr.modules.organization.entity.Department;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DepartmentMapper extends BaseMapper<Department> {
    @Select("SELECT * FROM department ORDER BY level, sort_order, id")
    List<Department> selectAllIncludingDeleted();

    @Select("SELECT * FROM department WHERE id = #{id}")
    Department selectIncludingDeletedById(Long id);
}
