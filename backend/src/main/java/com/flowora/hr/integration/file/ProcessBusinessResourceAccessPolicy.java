package com.flowora.hr.integration.file;

import com.flowora.hr.common.security.BusinessResourceAccessPolicy;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.modules.process.service.ProcessAttachmentAccessService;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ProcessBusinessResourceAccessPolicy implements BusinessResourceAccessPolicy {
    public static final String BUSINESS_TYPE = "PROCESS_INSTANCE";

    private final ProcessAttachmentAccessService processes;

    public ProcessBusinessResourceAccessPolicy(ProcessAttachmentAccessService processes) {
        this.processes = processes;
    }

    @Override
    public Set<String> businessTypes() {
        return Set.of(BUSINESS_TYPE);
    }

    @Override
    public boolean canAccess(CurrentUser user, String businessType, Long businessId, String action) {
        return BUSINESS_TYPE.equals(businessType) && processes.canAccess(user, businessId, action);
    }
}
