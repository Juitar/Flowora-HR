package com.flowora.hr.modules.salary.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.dto.SalaryAdjustmentCommand;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryAdjustment;
import com.flowora.hr.modules.salary.entity.SalaryDetail;
import com.flowora.hr.modules.salary.entity.SalaryItem;
import com.flowora.hr.modules.salary.entity.SalaryProfileSnapshot;
import com.flowora.hr.modules.salary.mapper.SalaryAdjustmentMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryDetailMapper;
import com.flowora.hr.modules.salary.mapper.SalaryItemMapper;
import com.flowora.hr.modules.salary.mapper.SalaryProfileSnapshotMapper;
import com.flowora.hr.modules.salary.service.impl.SalaryAdjustmentServiceImpl;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SalaryAdjustmentServiceTests {
    private final SalaryBatchMapper batchMapper = mock(SalaryBatchMapper.class);
    private final SalaryAdjustmentMapper adjustmentMapper = mock(SalaryAdjustmentMapper.class);
    private final SalaryDetailMapper detailMapper = mock(SalaryDetailMapper.class);
    private final SalaryItemMapper itemMapper = mock(SalaryItemMapper.class);
    private final SalaryProfileSnapshotMapper snapshotMapper = mock(SalaryProfileSnapshotMapper.class);
    private final SalaryAdjustmentService service = new SalaryAdjustmentServiceImpl(batchMapper, adjustmentMapper,
            detailMapper, itemMapper, snapshotMapper, new SalaryBatchStateMachine());

    @Test
    void verifiesEmployeeAccountAndEditableItemBeforeAdjustment() {
        SalaryBatch batch = batch("CALCULATED", 3);
        SalaryProfileSnapshot snapshot = new SalaryProfileSnapshot();
        snapshot.setAccountId(10L);
        SalaryItem item = new SalaryItem();
        item.setId(20L);
        item.setAccountId(10L);
        item.setItemCode("BONUS");
        item.setIsEditable(true);
        item.setStatus("ENABLED");
        SalaryDetail detail = new SalaryDetail();
        detail.setAmount(new BigDecimal("100"));
        when(batchMapper.selectById(1L)).thenReturn(batch);
        when(snapshotMapper.selectOne(any())).thenReturn(snapshot);
        when(itemMapper.selectById(20L)).thenReturn(item);
        when(detailMapper.selectOne(any())).thenReturn(detail);
        when(batchMapper.updateById(batch)).thenReturn(1);

        var adjustment = service.add(1L, command(3));

        assertEquals("BONUS", adjustment.getItemCode());
        assertEquals(new BigDecimal("100"), adjustment.getBeforeAmount());
        assertEquals("DRAFT", batch.getStatus());
        verify(adjustmentMapper).insert(adjustment);
    }

    @Test
    void rejectsNonEditableOrForeignAccountItem() {
        SalaryBatch batch = batch("CALCULATED", 3);
        SalaryProfileSnapshot snapshot = new SalaryProfileSnapshot();
        snapshot.setAccountId(10L);
        SalaryItem item = new SalaryItem();
        item.setAccountId(11L);
        item.setIsEditable(true);
        item.setStatus("ENABLED");
        when(batchMapper.selectById(1L)).thenReturn(batch);
        when(snapshotMapper.selectOne(any())).thenReturn(snapshot);
        when(itemMapper.selectById(20L)).thenReturn(item);

        assertThrows(BusinessException.class, () -> service.add(1L, command(3)));
        verify(adjustmentMapper, never()).insert(any(SalaryAdjustment.class));
    }

    @Test
    void rejectsStaleVersionAndPostApprovalAdjustment() {
        when(batchMapper.selectById(1L)).thenReturn(batch("APPROVED", 3), batch("CALCULATED", 4));

        assertThrows(BusinessException.class, () -> service.add(1L, command(3)));
        assertThrows(BusinessException.class, () -> service.add(1L, command(3)));
    }

    private SalaryAdjustmentCommand command(int version) {
        return new SalaryAdjustmentCommand(7L, 20L, new BigDecimal("150"),
                "绩效调整", 8L, version);
    }

    private SalaryBatch batch(String status, int version) {
        SalaryBatch batch = new SalaryBatch();
        batch.setId(1L);
        batch.setStatus(status);
        batch.setVersion(version);
        return batch;
    }
}
