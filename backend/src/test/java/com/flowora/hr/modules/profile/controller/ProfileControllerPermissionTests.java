package com.flowora.hr.modules.profile.controller;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.modules.profile.service.ProfileService;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ProfileControllerPermissionTests {
    private final ProfileService profiles = mock(ProfileService.class);

    @Test
    void guardsEveryProfileCapabilityBeforeCallingTheService() {
        assertDenied("profile:me:view", controller("profile:me:view")::me);
        assertDenied("profile:me:update", () -> controller("profile:me:update").update(Map.of(), 1));
        assertDenied("profile:attendance:view",
                () -> controller("profile:attendance:view").attendance("2026-07"));
        assertDenied("profile:payslip:view",
                () -> controller("profile:payslip:view").payslips(2026));
        assertDenied("profile:security:manage",
                () -> controller("profile:security:manage").loginLogs());
        verifyNoInteractions(profiles);
    }

    private ProfileController controller(String deniedPermission) {
        PermissionGuard permissions = mock(PermissionGuard.class);
        doThrow(new BusinessException(ErrorCodes.FORBIDDEN, "denied"))
                .when(permissions).require(deniedPermission);
        return new ProfileController(profiles, permissions);
    }

    private void assertDenied(String permission, Runnable invocation) {
        assertThatThrownBy(invocation::run).isInstanceOf(BusinessException.class);
    }
}
