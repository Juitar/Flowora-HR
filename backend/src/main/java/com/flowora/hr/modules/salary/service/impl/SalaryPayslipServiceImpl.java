package com.flowora.hr.modules.salary.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.salary.dto.SalaryPayslipItemView;
import com.flowora.hr.modules.salary.dto.SalaryPayslipView;
import com.flowora.hr.modules.salary.entity.Payslip;
import com.flowora.hr.modules.salary.entity.SalaryDetail;
import com.flowora.hr.modules.salary.integration.SalarySecondFactorGateway;
import com.flowora.hr.modules.salary.mapper.PayslipMapper;
import com.flowora.hr.modules.salary.mapper.SalaryDetailMapper;
import com.flowora.hr.modules.salary.service.SalaryPayslipService;
import com.flowora.hr.modules.salary.service.SalaryTechnicalException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class SalaryPayslipServiceImpl implements SalaryPayslipService {
    private final PayslipMapper payslipMapper;
    private final SalaryDetailMapper detailMapper;
    private final ObjectProvider<SalarySecondFactorGateway> secondFactorProvider;

    public SalaryPayslipServiceImpl(PayslipMapper payslipMapper, SalaryDetailMapper detailMapper,
                                    ObjectProvider<SalarySecondFactorGateway> secondFactorProvider) {
        this.payslipMapper = payslipMapper;
        this.detailMapper = detailMapper;
        this.secondFactorProvider = secondFactorProvider;
    }

    @Override
    @Transactional
    public SalaryPayslipView viewMine(Long payslipId, Long employeeId, Long userId, String ticket) {
        if (payslipId == null || employeeId == null || userId == null) throw forbidden();
        Payslip payslip = payslipMapper.selectById(payslipId);
        if (payslip == null || !Objects.equals(employeeId, payslip.getEmployeeId())
                || !Set.of("PUBLISHED", "READ").contains(payslip.getPublishStatus())) {
            throw forbidden();
        }
        if (payslip.getFirstReadTime() == null) {
            if (ticket == null || ticket.isBlank()) {
                throw new BusinessException(2_01_020, "首次查看工资条需要二次验证凭证");
            }
            SalarySecondFactorGateway gateway = secondFactorProvider.getIfAvailable();
            if (gateway == null) throw new SalaryTechnicalException("认证模块二次验证契约尚未装配");
            gateway.consume(ticket, userId, "PAYSLIP_VIEW", payslipId);
            LocalDateTime readTime = LocalDateTime.now();
            if (payslipMapper.markFirstRead(payslipId, employeeId, readTime) == 1) {
                payslip.setFirstReadTime(readTime);
                payslip.setPublishStatus("READ");
            } else {
                payslip = payslipMapper.selectById(payslipId);
                if (payslip == null || payslip.getFirstReadTime() == null) {
                    throw new SalaryTechnicalException("工资条首次查看状态写入失败");
                }
            }
        }
        List<SalaryPayslipItemView> items = detailMapper.selectList(new LambdaQueryWrapper<SalaryDetail>()
                        .eq(SalaryDetail::getBatchId, payslip.getBatchId())
                        .eq(SalaryDetail::getEmployeeId, employeeId)
                        .orderByAsc(SalaryDetail::getId))
                .stream().map(item -> new SalaryPayslipItemView(item.getItemCode(), item.getItemName(),
                        item.getAmount(), item.getSourceType())).toList();
        return new SalaryPayslipView(payslip.getId(), payslip.getEmployeeId(), payslip.getSalaryMonth(),
                payslip.getGrossSalary(), payslip.getDeductionAmount(), payslip.getTaxAmount(),
                payslip.getNetSalary(), payslip.getPublishStatus(), payslip.getFirstReadTime(), items);
    }

    private BusinessException forbidden() {
        return new BusinessException(2_08_005, "工资条不存在或无权查看");
    }
}
