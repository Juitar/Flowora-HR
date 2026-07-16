package com.flowora.hr.modules.process.service;

import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.vo.PageVO;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;
import com.flowora.hr.modules.process.vo.ProcessInstanceVO;
import com.flowora.hr.modules.process.vo.ProcessTaskVO;

import java.time.LocalDateTime;

public interface ProcessQueryService {
    default PageVO<ProcessTaskVO> myPending(long page, long pageSize, String processType, String keyword,
                                             AuthPrincipal principal) {
        return myPending(page, pageSize, processType, keyword, null, null, principal);
    }

    PageVO<ProcessTaskVO> myPending(long page, long pageSize, String processType, String keyword,
                                     LocalDateTime submittedFrom, LocalDateTime submittedBefore,
                                     AuthPrincipal principal);

    default PageVO<ProcessTaskVO> myCompleted(long page, long pageSize, String processType, String status,
                                               String keyword, AuthPrincipal principal) {
        return myCompleted(page, pageSize, processType, status, keyword, null, null, principal);
    }

    PageVO<ProcessTaskVO> myCompleted(long page, long pageSize, String processType, String status,
                                       String keyword, LocalDateTime submittedFrom,
                                       LocalDateTime submittedBefore, AuthPrincipal principal);

    default PageVO<ProcessInstanceVO> myInstances(long page, long pageSize, String processType, String status,
                                                   String keyword, AuthPrincipal principal) {
        return myInstances(page, pageSize, processType, status, keyword, null, null, principal);
    }

    PageVO<ProcessInstanceVO> myInstances(long page, long pageSize, String processType, String status,
                                           String keyword, LocalDateTime submittedFrom,
                                           LocalDateTime submittedBefore, AuthPrincipal principal);

    ProcessDetailVO detail(Long instanceId, AuthPrincipal principal);
}
