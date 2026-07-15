package com.flowora.hr.modules.process.service;

import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.vo.PageVO;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;
import com.flowora.hr.modules.process.vo.ProcessInstanceVO;
import com.flowora.hr.modules.process.vo.ProcessTaskVO;

public interface ProcessQueryService {
    PageVO<ProcessTaskVO> myPending(long page, long pageSize, String processType, String keyword,
                                     AuthPrincipal principal);

    PageVO<ProcessTaskVO> myCompleted(long page, long pageSize, String processType, String status,
                                       String keyword, AuthPrincipal principal);

    PageVO<ProcessInstanceVO> myInstances(long page, long pageSize, String processType, String status,
                                           String keyword, AuthPrincipal principal);

    ProcessDetailVO detail(Long instanceId, AuthPrincipal principal);
}
