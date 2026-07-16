package com.flowora.hr.modules.process.service;

import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.vo.ProcessStatisticsSummaryVO;
import com.flowora.hr.modules.process.vo.ProcessStatisticsTrendVO;

public interface ProcessStatisticsService {
    ProcessStatisticsSummaryVO summary(int days, AuthPrincipal principal);

    ProcessStatisticsTrendVO trend(int days, AuthPrincipal principal);
}
