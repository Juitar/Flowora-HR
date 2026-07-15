package com.flowora.hr.modules.process.service;

import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.model.ProcessOutboxStatus;
import com.flowora.hr.modules.process.vo.PageVO;
import com.flowora.hr.modules.process.vo.ProcessOutboxEventVO;

public interface ProcessOutboxManagementService {
    PageVO<ProcessOutboxEventVO> list(long page, long pageSize, ProcessOutboxStatus status, String eventType);

    ProcessOutboxEventVO retry(Long id, AuthPrincipal principal);
}
