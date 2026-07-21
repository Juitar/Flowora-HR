package com.flowora.hr.common.security;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class CompositeBusinessResourceAuthorization implements BusinessResourceAuthorization {
    private final Map<String, BusinessResourceAccessPolicy> policies;

    public CompositeBusinessResourceAuthorization(List<BusinessResourceAccessPolicy> policies) {
        Map<String, BusinessResourceAccessPolicy> indexed = new LinkedHashMap<>();
        for (BusinessResourceAccessPolicy policy : policies) {
            for (String businessType : policy.businessTypes()) {
                BusinessResourceAccessPolicy previous = indexed.putIfAbsent(businessType, policy);
                if (previous != null) {
                    throw new IllegalStateException("重复的文件业务授权策略: " + businessType);
                }
            }
        }
        this.policies = Map.copyOf(indexed);
    }

    @Override
    public boolean canAccess(CurrentUser user, String businessType, Long businessId, String action) {
        if (user == null || businessType == null || businessType.isBlank()
                || businessId == null || action == null || action.isBlank()) {
            return false;
        }
        BusinessResourceAccessPolicy policy = policies.get(businessType);
        if (policy == null) return false;
        try {
            return policy.canAccess(user, businessType, businessId, action);
        } catch (RuntimeException exception) {
            return false;
        }
    }
}
