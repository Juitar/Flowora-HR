package com.flowora.hr.modules.organization.integration;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;

public class UnavailableOrganizationDataScopeGateway implements OrganizationDataScopeGateway {
    @Override
    public ResolvedDataScope resolve(String permissionCode) {
        throw new BusinessException(OrganizationErrorCode.INTEGRATION_UNAVAILABLE, "权限中心数据范围服务尚未接入");
    }
}
