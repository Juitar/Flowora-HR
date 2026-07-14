package com.flowora.hr.modules.organization.service;

public interface OrganizationVersionService {
    String currentVersion();

    long lockAndVerify(String expectedVersion);

    long lockAndIncrement(long operatorId);

    long incrementLocked(long operatorId);

    String encode(long revision);
}
