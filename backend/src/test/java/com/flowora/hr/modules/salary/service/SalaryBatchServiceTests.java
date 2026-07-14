package com.flowora.hr.modules.salary.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.dto.CreateSalaryBatchCommand;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryBatchMember;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMemberMapper;
import com.flowora.hr.modules.salary.service.impl.SalaryBatchServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class SalaryBatchServiceTests {
    private final SalaryBatchMapper batchMapper = mock(SalaryBatchMapper.class);
    private final SalaryBatchMemberMapper memberMapper = mock(SalaryBatchMemberMapper.class);
    private final SalaryBatchService service = new SalaryBatchServiceImpl(batchMapper, memberMapper);

    @Test
    void createsBatchAndImmutableEmployeeScopeSnapshotTogether() {
        doAnswer(invocation -> {
            SalaryBatch batch = invocation.getArgument(0);
            batch.setId(10L);
            return 1;
        }).when(batchMapper).insert(any(SalaryBatch.class));

        SalaryBatch batch = service.create(command(List.of(7L, 8L)));

        assertEquals(10L, batch.getId());
        assertEquals("DRAFT", batch.getStatus());
        verify(memberMapper, org.mockito.Mockito.times(2)).insert(any(SalaryBatchMember.class));
    }

    @Test
    void rejectsDuplicateEmployeeScopeBeforeWriting() {
        assertThrows(BusinessException.class, () -> service.create(command(List.of(7L, 7L))));
        verify(batchMapper, never()).insert(any(SalaryBatch.class));
    }

    private CreateSalaryBatchCommand command(List<Long> employeeIds) {
        return new CreateSalaryBatchCommand("2026-07", "2026年7月工资",
                "SAL2026070001", "研发部员工", employeeIds, 1L);
    }
}
