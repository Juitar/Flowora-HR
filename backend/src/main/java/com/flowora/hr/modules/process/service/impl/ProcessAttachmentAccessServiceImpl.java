package com.flowora.hr.modules.process.service.impl;

import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.permission.dto.DataScopeResolveRequest;
import com.flowora.hr.modules.permission.model.DataScopeContext;
import com.flowora.hr.modules.permission.service.DataScopeApplicationService;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.entity.ProcessTask;
import com.flowora.hr.modules.process.mapper.ProcessInstanceMapper;
import com.flowora.hr.modules.process.mapper.ProcessTaskMapper;
import com.flowora.hr.modules.process.model.ProcessStatus;
import com.flowora.hr.modules.process.service.ProcessAttachmentAccessService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;

@Service
public class ProcessAttachmentAccessServiceImpl implements ProcessAttachmentAccessService {
    private static final Set<String> READ_ACTIONS = Set.of("view", "preview", "download");
    private static final Set<String> OWNER_WRITE_ACTIONS = Set.of("bind", "delete");

    private final ProcessInstanceMapper instances;
    private final ProcessTaskMapper tasks;
    private final DataScopeApplicationService dataScopes;

    public ProcessAttachmentAccessServiceImpl(ProcessInstanceMapper instances,
                                              ProcessTaskMapper tasks,
                                              DataScopeApplicationService dataScopes) {
        this.instances = instances;
        this.tasks = tasks;
        this.dataScopes = dataScopes;
    }

    @Override
    public boolean canAccess(CurrentUser user, Long processInstanceId, String action) {
        if (user == null || user.userId() == null || processInstanceId == null || action == null) return false;
        String normalizedAction = action.trim().toLowerCase();
        if (!READ_ACTIONS.contains(normalizedAction) && !OWNER_WRITE_ACTIONS.contains(normalizedAction)) return false;
        if (READ_ACTIONS.contains(normalizedAction) && !user.hasAuthority("process:instance:view")) return false;

        ProcessInstance instance = instances.selectById(processInstanceId);
        if (instance == null || Boolean.TRUE.equals(instance.getIsDeleted())) return false;

        boolean applicant = Objects.equals(user.userId(), instance.getApplicantUserId());
        if (OWNER_WRITE_ACTIONS.contains(normalizedAction)) {
            return applicant && ProcessStatus.RUNNING.name().equals(instance.getStatus());
        }
        if (applicant) return true;

        ProcessTask currentTask = tasks.selectCurrentByInstance(processInstanceId);
        if ((currentTask != null && Objects.equals(user.userId(), currentTask.getAssigneeUserId()))
                || tasks.countByInstanceAndAssignee(processInstanceId, user.userId()) > 0) {
            return true;
        }
        if (user.employeeId() == null || instance.getApplicantEmployeeId() == null) return false;

        DataScopeContext scope = dataScopes.resolve(new DataScopeResolveRequest(
                user.userId(), user.employeeId(), instance.getBusinessModule(),
                "process:instance:view", null, instance.getApplicantEmployeeId(),
                LocalDateTime.now(), "process-attachment:" + processInstanceId + ":" + user.userId()
        ));
        return scope != null && scope.allowed();
    }
}
