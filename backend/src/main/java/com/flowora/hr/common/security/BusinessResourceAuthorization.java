package com.flowora.hr.common.security;
public interface BusinessResourceAuthorization { boolean canAccess(CurrentUser user, String businessType, Long businessId, String action); }
