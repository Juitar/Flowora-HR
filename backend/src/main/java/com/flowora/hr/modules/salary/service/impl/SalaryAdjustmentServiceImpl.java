package com.flowora.hr.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.dto.SalaryAdjustmentCommand;
import com.flowora.hr.modules.salary.entity.SalaryAdjustment;
import com.flowora.hr.modules.salary.entity.SalaryBatch;
import com.flowora.hr.modules.salary.entity.SalaryDetail;
import com.flowora.hr.modules.salary.entity.SalaryItem;
import com.flowora.hr.modules.salary.entity.SalaryProfileSnapshot;
import com.flowora.hr.modules.salary.mapper.SalaryAdjustmentMapper;
import com.flowora.hr.modules.salary.mapper.SalaryBatchMapper;
import com.flowora.hr.modules.salary.mapper.SalaryDetailMapper;
import com.flowora.hr.modules.salary.mapper.SalaryItemMapper;
import com.flowora.hr.modules.salary.mapper.SalaryProfileSnapshotMapper;
import com.flowora.hr.modules.salary.service.SalaryAdjustmentService;
import com.flowora.hr.modules.salary.service.SalaryBatchStateMachine;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;

@Service
public class SalaryAdjustmentServiceImpl implements SalaryAdjustmentService {
    private static final Set<String> ADJUSTABLE_STATUSES = Set.of("CALCULATED", "REJECTED");

    private final SalaryBatchMapper batchMapper;
    private final SalaryAdjustmentMapper adjustmentMapper;
    private final SalaryDetailMapper detailMapper;
    private final SalaryItemMapper itemMapper;
    private final SalaryProfileSnapshotMapper snapshotMapper;
    private final SalaryBatchStateMachine stateMachine;

    public SalaryAdjustmentServiceImpl(SalaryBatchMapper batchMapper, SalaryAdjustmentMapper adjustmentMapper,
                                       SalaryDetailMapper detailMapper, SalaryItemMapper itemMapper,
                                       SalaryProfileSnapshotMapper snapshotMapper,
                                       SalaryBatchStateMachine stateMachine) {
        this.batchMapper = batchMapper;
        this.adjustmentMapper = adjustmentMapper;
        this.detailMapper = detailMapper;
        this.itemMapper = itemMapper;
        this.snapshotMapper = snapshotMapper;
        this.stateMachine = stateMachine;
    }

    @Override
    @Transactional
    public SalaryAdjustment add(Long batchId, SalaryAdjustmentCommand command) {
        SalaryBatch batch = requireAdjustableBatch(batchId, command);
        SalaryItem item = requireEditableItem(batchId, command.employeeId(), command.salaryItemId());
        SalaryDetail detail = detailMapper.selectOne(new LambdaQueryWrapper<SalaryDetail>()
                .eq(SalaryDetail::getBatchId, batchId)
                .eq(SalaryDetail::getEmployeeId, command.employeeId())
                .eq(SalaryDetail::getItemCode, item.getItemCode()));
        if (detail == null) {
            throw business("待调整的员工薪资明细不存在");
        }
        SalaryAdjustment adjustment = new SalaryAdjustment();
        adjustment.setBatchId(batchId);
        adjustment.setEmployeeId(command.employeeId());
        adjustment.setItemCode(item.getItemCode());
        adjustment.setBeforeAmount(detail.getAmount());
        adjustment.setAfterAmount(command.afterAmount());
        adjustment.setReason(command.reason());
        adjustment.setOperatorId(command.operatorId());
        adjustment.setCreateTime(LocalDateTime.now());
        adjustmentMapper.insert(adjustment);
        returnToDraft(batch);
        return adjustment;
    }

    @Override
    @Transactional
    public SalaryAdjustment update(Long batchId, Long adjustmentId, SalaryAdjustmentCommand command) {
        SalaryBatch batch = requireAdjustableBatch(batchId, command);
        SalaryAdjustment adjustment = requireAdjustment(batchId, adjustmentId);
        if (!Objects.equals(adjustment.getEmployeeId(), command.employeeId())) {
            throw business("调整记录与员工不匹配");
        }
        SalaryItem item = requireEditableItem(batchId, command.employeeId(), command.salaryItemId());
        if (!Objects.equals(adjustment.getItemCode(), item.getItemCode())) {
            throw business("调整记录不允许更换薪资项");
        }
        adjustment.setAfterAmount(command.afterAmount());
        adjustment.setReason(command.reason());
        adjustment.setOperatorId(command.operatorId());
        adjustmentMapper.updateById(adjustment);
        returnToDraft(batch);
        return adjustment;
    }

    @Override
    @Transactional
    public void delete(Long batchId, Long adjustmentId, Integer version) {
        SalaryBatch batch = batchMapper.selectById(batchId);
        if (batch == null || !ADJUSTABLE_STATUSES.contains(batch.getStatus())) {
            throw business("当前薪资批次不允许删除调整项");
        }
        checkVersion(batch, version);
        SalaryAdjustment adjustment = requireAdjustment(batchId, adjustmentId);
        adjustmentMapper.deleteById(adjustment.getId());
        returnToDraft(batch);
    }

    private SalaryBatch requireAdjustableBatch(Long batchId, SalaryAdjustmentCommand command) {
        validateCommand(command);
        SalaryBatch batch = batchMapper.selectById(batchId);
        if (batch == null || !ADJUSTABLE_STATUSES.contains(batch.getStatus())) {
            throw business("当前薪资批次不允许调整");
        }
        checkVersion(batch, command.version());
        return batch;
    }

    private SalaryItem requireEditableItem(Long batchId, Long employeeId, Long salaryItemId) {
        SalaryProfileSnapshot snapshot = snapshotMapper.selectOne(new LambdaQueryWrapper<SalaryProfileSnapshot>()
                .eq(SalaryProfileSnapshot::getBatchId, batchId)
                .eq(SalaryProfileSnapshot::getEmployeeId, employeeId));
        SalaryItem item = itemMapper.selectById(salaryItemId);
        if (snapshot == null || item == null || !Objects.equals(snapshot.getAccountId(), item.getAccountId())
                || !Boolean.TRUE.equals(item.getIsEditable()) || !"ENABLED".equals(item.getStatus())) {
            throw business("薪资项不属于员工账套或不允许人工调整");
        }
        return item;
    }

    private SalaryAdjustment requireAdjustment(Long batchId, Long adjustmentId) {
        SalaryAdjustment adjustment = adjustmentMapper.selectById(adjustmentId);
        if (adjustment == null || !Objects.equals(adjustment.getBatchId(), batchId)) {
            throw business("薪资调整记录不存在");
        }
        return adjustment;
    }

    private void returnToDraft(SalaryBatch batch) {
        batch.setStatus(stateMachine.transition(batch.getStatus(), "ADJUST"));
        if (batchMapper.updateById(batch) != 1) {
            throw new BusinessException(2_08_004, "薪资批次版本冲突");
        }
    }

    private void checkVersion(SalaryBatch batch, Integer version) {
        if (!Objects.equals(batch.getVersion(), version)) {
            throw new BusinessException(2_08_004, "薪资批次版本冲突");
        }
    }

    private void validateCommand(SalaryAdjustmentCommand command) {
        if (command == null || command.employeeId() == null || command.salaryItemId() == null
                || command.afterAmount() == null || command.reason() == null || command.reason().isBlank()
                || command.reason().length() > 500 || command.operatorId() == null || command.version() == null) {
            throw business("薪资调整参数不完整");
        }
    }

    private BusinessException business(String message) {
        return new BusinessException(2_08_001, message);
    }
}
