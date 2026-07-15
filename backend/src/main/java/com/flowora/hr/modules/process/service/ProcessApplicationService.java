package com.flowora.hr.modules.process.service;

import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.dto.CancelProcessRequest;
import com.flowora.hr.modules.process.dto.StartProcessRequest;
import com.flowora.hr.modules.process.dto.StartProcessCommand;
import com.flowora.hr.modules.process.dto.TaskActionRequest;
import com.flowora.hr.modules.process.dto.UrgeTaskRequest;
import com.flowora.hr.modules.process.vo.PageVO;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;
import com.flowora.hr.modules.process.vo.ProcessInstanceVO;
import com.flowora.hr.modules.process.vo.ProcessTaskVO;

public interface ProcessApplicationService {
    ProcessDetailVO start(StartProcessRequest request, AuthPrincipal principal);
    ProcessDetailVO start(StartProcessCommand command, AuthPrincipal principal);
    PageVO<ProcessTaskVO> myPending(long page, long pageSize, String processType, String keyword, AuthPrincipal principal);
    PageVO<ProcessTaskVO> myCompleted(long page, long pageSize, String processType, String status, String keyword, AuthPrincipal principal);
    PageVO<ProcessInstanceVO> myInstances(long page, long pageSize, String processType, String status, String keyword, AuthPrincipal principal);
    ProcessDetailVO detail(Long instanceId, AuthPrincipal principal);
    ProcessDetailVO approve(Long taskId, TaskActionRequest request, AuthPrincipal principal);
    ProcessDetailVO reject(Long taskId, TaskActionRequest request, AuthPrincipal principal);
    ProcessDetailVO urge(Long taskId, UrgeTaskRequest request, AuthPrincipal principal);
    ProcessDetailVO cancel(Long instanceId, CancelProcessRequest request, AuthPrincipal principal);
}
