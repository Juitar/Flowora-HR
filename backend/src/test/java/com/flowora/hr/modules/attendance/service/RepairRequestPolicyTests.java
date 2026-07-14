package com.flowora.hr.modules.attendance.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.mapper.RepairRequestMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RepairRequestPolicyTests {
    @Test
    void enforcesTwoRequestsPerNaturalMonth() {
        RepairRequestMapper mapper = mock(RepairRequestMapper.class);
        when(mapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L, 2L);
        RepairRequestPolicy policy = new RepairRequestPolicy(mapper);

        assertDoesNotThrow(() -> policy.validateCanSubmit(1L, "2026-07"));
        assertThrows(BusinessException.class, () -> policy.validateCanSubmit(1L, "2026-07"));
    }
}
