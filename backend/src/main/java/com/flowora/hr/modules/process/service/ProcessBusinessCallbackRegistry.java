package com.flowora.hr.modules.process.service;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.definition.ProcessDefinition;
import com.flowora.hr.modules.process.entity.ProcessInstance;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import com.flowora.hr.modules.process.port.ProcessBusinessCallback;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProcessBusinessCallbackRegistry {
    private final List<ProcessBusinessCallback> callbacks;

    public ProcessBusinessCallbackRegistry(List<ProcessBusinessCallback> callbacks) {
        this.callbacks = List.copyOf(callbacks);
    }

    public void ensureAvailable(ProcessDefinition definition) {
        if (!isAvailable(definition)) throw unavailable();
    }

    public boolean isAvailable(ProcessDefinition definition) {
        return !definition.businessCallbackRequired() || callback(definition.processType()) != null;
    }

    public void onApproved(ProcessDefinition definition, ProcessInstance instance, String requestId) {
        ProcessBusinessCallback callback = callback(definition.processType());
        if (callback != null) callback.onApproved(instance, requestId);
        else if (definition.businessCallbackRequired()) throw unavailable();
    }

    private ProcessBusinessCallback callback(String type) {
        return callbacks.stream().filter(item -> item.supports(type)).findFirst().orElse(null);
    }

    private BusinessException unavailable() {
        return new BusinessException(ProcessErrorCode.PROCESS_TYPE_UNAVAILABLE,
                "流程依赖的业务回调尚未接入", HttpStatus.SERVICE_UNAVAILABLE);
    }
}
