package com.flowora.hr.modules.organization.enums;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;

import java.util.Locale;

public enum OrganizationLoadMode {
    LAZY,
    FULL;

    public static OrganizationLoadMode parse(String value) {
        try {
            return value == null ? LAZY : valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(OrganizationErrorCode.ORGANIZATION_DATA_INCONSISTENT,
                    "loadMode仅支持LAZY或FULL");
        }
    }
}
