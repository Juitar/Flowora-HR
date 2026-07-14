package com.flowora.hr.modules.organization.integration;

public interface OrganizationDataScopeGateway {
    ResolvedDataScope resolve(String permissionCode);
}
