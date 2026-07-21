package com.flowora.hr.modules.process.service;

import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.dto.CancelProcessRequest;
import com.flowora.hr.modules.process.dto.StartProcessCommand;
import com.flowora.hr.modules.process.dto.TaskActionRequest;
import com.flowora.hr.modules.process.dto.UrgeTaskRequest;
import com.flowora.hr.modules.process.vo.ProcessDetailVO;

public interface ProcessApplicationService extends ProcessQueryService {
    ProcessDetailVO start(StartProcessCommand command, AuthPrincipal principal);
    ProcessDetailVO detail(Long instanceId, AuthPrincipal principal);
    ProcessDetailVO approve(Long taskId, TaskActionRequest request, AuthPrincipal principal);
    ProcessDetailVO reject(Long taskId, TaskActionRequest request, AuthPrincipal principal);
    ProcessDetailVO urge(Long taskId, UrgeTaskRequest request, AuthPrincipal principal);
    ProcessDetailVO cancel(Long instanceId, CancelProcessRequest request, AuthPrincipal principal);
}
