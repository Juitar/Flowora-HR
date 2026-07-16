package com.flowora.hr.modules.process.vo;

import java.time.LocalDate;
import java.util.List;

public record ProcessStatisticsTrendVO(
        int periodDays,
        LocalDate fromDate,
        LocalDate toDate,
        List<ProcessTrendPointVO> points
) {
}
