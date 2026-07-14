package com.flowora.hr.modules.attendance.service.impl;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.attendance.entity.MonthlySummary;
import com.flowora.hr.modules.attendance.mapper.MonthlySummaryMapper;
import com.flowora.hr.modules.attendance.service.AttendanceMonthlyReviewService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AttendanceMonthlyReviewServiceImpl implements AttendanceMonthlyReviewService {
    private final MonthlySummaryMapper monthlySummaryMapper;

    public AttendanceMonthlyReviewServiceImpl(MonthlySummaryMapper monthlySummaryMapper) {
        this.monthlySummaryMapper = monthlySummaryMapper;
    }

    @Override
    @Transactional
    public MonthlySummary review(Long summaryId, String action, Long reviewerId) {
        MonthlySummary summary = monthlySummaryMapper.selectById(summaryId);
        if (summary == null) {
            throw new BusinessException(2_07_007, "月报不存在");
        }
        String targetStatus = targetStatus(summary.getStatus(), action);
        summary.setStatus(targetStatus);
        if ("CONFIRMED".equals(targetStatus)) {
            summary.setReviewerId(reviewerId);
            summary.setReviewTime(LocalDateTime.now());
        } else if ("GENERATED".equals(targetStatus)) {
            summary.setReviewerId(null);
            summary.setReviewTime(null);
        }
        monthlySummaryMapper.updateById(summary);
        return summary;
    }

    private String targetStatus(String current, String action) {
        if ("GENERATED".equals(current) && "SUBMIT".equals(action)) {
            return "REVIEWING";
        }
        if ("REVIEWING".equals(current) && "CONFIRM".equals(action)) {
            return "CONFIRMED";
        }
        if ("REVIEWING".equals(current) && "RETURN".equals(action)) {
            return "GENERATED";
        }
        throw new BusinessException(2_07_007, "月报状态不允许当前操作");
    }
}
