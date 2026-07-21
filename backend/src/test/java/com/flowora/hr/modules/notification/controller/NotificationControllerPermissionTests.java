package com.flowora.hr.modules.notification.controller;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.modules.notification.mapper.NotificationMessageMapper;
import com.flowora.hr.modules.notification.mapper.NotificationSendLogMapper;
import com.flowora.hr.modules.notification.mapper.NotificationTemplateMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class NotificationControllerPermissionTests {
    private final CurrentUserProvider users = mock(CurrentUserProvider.class);
    private final NotificationMessageMapper messages = mock(NotificationMessageMapper.class);
    private final NotificationTemplateMapper templates = mock(NotificationTemplateMapper.class);
    private final NotificationSendLogMapper logs = mock(NotificationSendLogMapper.class);

    @Test
    void guardsUserAndAdministrationCapabilitiesBeforeReadingData() {
        assertDenied(() -> controller("notify:message:view").list());
        assertDenied(() -> controller("notify:message:read").read(1L));
        assertDenied(() -> controller("notify:template:manage").templates());
        assertDenied(() -> controller("notify:log:view").sendLogs());
        verifyNoInteractions(users, messages, templates, logs);
    }

    private NotificationController controller(String deniedPermission) {
        PermissionGuard permissions = mock(PermissionGuard.class);
        doThrow(new BusinessException(ErrorCodes.FORBIDDEN, "denied"))
                .when(permissions).require(deniedPermission);
        return new NotificationController(users, messages, templates, logs, permissions);
    }

    private void assertDenied(Runnable invocation) {
        assertThatThrownBy(invocation::run).isInstanceOf(BusinessException.class);
    }
}
