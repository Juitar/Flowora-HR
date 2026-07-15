package com.flowora.hr.modules.process.definition;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ProcessDefinitionRegistry {
    private final Map<String, ProcessDefinition> definitions;

    public ProcessDefinitionRegistry() {
        definitions = new LinkedHashMap<>();
        register(definition("ATTENDANCE_CORRECTION", "补卡审批", false,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER)));
        register(definition("SHORT_LEAVE", "短期请假审批", true,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER)));
        register(definition("LONG_LEAVE", "多级请假审批", true,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST),
                node("CEO_REVIEW", "CEO终审", ApproverSource.CEO)));
        register(definition("ONBOARDING", "入职审批", true,
                node("DEPARTMENT_MANAGER", "用人部门主管审批", ApproverSource.TARGET_DEPARTMENT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST)));
        register(definition("REGULARIZATION", "转正审批", true,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST)));
        register(definition("TRANSFER", "调岗审批", true,
                node("CURRENT_MANAGER", "原部门主管审批", ApproverSource.CURRENT_DEPARTMENT_MANAGER),
                node("TARGET_MANAGER", "新部门主管审批", ApproverSource.TARGET_DEPARTMENT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST),
                node("CEO_REVIEW", "CEO终审", ApproverSource.CEO)));
        register(definition("RESIGNATION", "离职审批", true,
                node("DIRECT_MANAGER", "直属上级审批", ApproverSource.DIRECT_MANAGER),
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST),
                node("CEO_REVIEW", "CEO终审", ApproverSource.CEO)));
        register(definition("PAYROLL_BATCH", "薪资批次审批", true,
                node("HR_REVIEW", "HR复核", ApproverSource.HR_SPECIALIST),
                node("CEO_REVIEW", "CEO终审", ApproverSource.CEO)));
    }

    public ProcessDefinition require(String processType) {
        ProcessDefinition definition = definitions.get(processType);
        if (definition == null) {
            throw new BusinessException(ProcessErrorCode.PROCESS_TYPE_UNSUPPORTED,
                    "当前流程类型尚未开放", HttpStatus.BAD_REQUEST);
        }
        return definition;
    }

    public List<ProcessDefinition> all() {
        return List.copyOf(definitions.values());
    }

    private void register(ProcessDefinition definition) {
        definitions.put(definition.processType(), definition);
    }

    private ProcessDefinition definition(String type, String name, boolean callback,
                                         ApprovalNodeDefinition... nodes) {
        return new ProcessDefinition(type, name, List.of(nodes), callback);
    }

    private ApprovalNodeDefinition node(String key, String name, ApproverSource source) {
        return new ApprovalNodeDefinition(key, name, source);
    }
}
