package com.flowora.hr.modules.process.service;

/** Controlled module-to-module query for a user's own pending approval count. */
public interface PendingApprovalQueryService {
    int countPending(Long requesterId, String requestId);
}
