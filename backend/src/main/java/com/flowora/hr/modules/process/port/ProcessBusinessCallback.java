package com.flowora.hr.modules.process.port;

import com.flowora.hr.modules.process.entity.ProcessInstance;

/**
 * Implemented by the owning business module. Implementations must be local,
 * transactional and idempotent by requestId; remote delivery belongs to the later Outbox stage.
 */
public interface ProcessBusinessCallback {
    boolean supports(String processType);
    void onApproved(ProcessInstance instance, String requestId);
}
