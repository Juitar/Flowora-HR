package com.flowora.hr.common.security;

import java.util.Set;

public interface BusinessResourceAccessPolicy {
    Set<String> businessTypes();

    boolean canAccess(CurrentUser user, String businessType, Long businessId, String action);
}
