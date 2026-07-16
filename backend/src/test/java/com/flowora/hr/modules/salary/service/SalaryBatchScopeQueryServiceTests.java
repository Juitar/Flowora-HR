package com.flowora.hr.modules.salary.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryBatchMember;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMemberMapper;
import com.flowora.hr.modules.salary.service.impl.SalaryBatchScopeQueryServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SalaryBatchScopeQueryServiceTests {
    @Test
    void exposesOnlyEmployeeIdsWithoutLeakingBatchEntities() {
        if (TableInfoHelper.getTableInfo(SalaryBatchMember.class) == null) {
            TableInfoHelper.initTableInfo(
                    new MapperBuilderAssistant(new MybatisConfiguration(), ""), SalaryBatchMember.class);
        }
        SalaryBatchMapper batches = mock(SalaryBatchMapper.class);
        SalaryBatchMemberMapper members = mock(SalaryBatchMemberMapper.class);
        when(batches.selectById(90L)).thenReturn(new SalaryBatch());
        SalaryBatchMember first = new SalaryBatchMember();
        first.setEmployeeId(100L);
        SalaryBatchMember duplicate = new SalaryBatchMember();
        duplicate.setEmployeeId(100L);
        SalaryBatchMember second = new SalaryBatchMember();
        second.setEmployeeId(101L);
        when(members.selectList(any())).thenReturn(List.of(first, duplicate, second));

        assertThat(new SalaryBatchScopeQueryServiceImpl(batches, members).employeeIds(90L))
                .containsExactly(100L, 101L);
    }
}
