package com.flowora.hr.modules.process.service;

import com.flowora.hr.common.security.CurrentUser;

public interface ProcessAttachmentAccessService {
    boolean canAccess(CurrentUser user, Long processInstanceId, String action);
}
