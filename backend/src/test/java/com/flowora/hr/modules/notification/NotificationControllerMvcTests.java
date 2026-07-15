package com.flowora.hr.modules.notification;

import com.flowora.hr.common.config.SecurityConfig;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.modules.notification.controller.NotificationController;
import com.flowora.hr.modules.notification.mapper.NotificationMessageMapper;
import com.flowora.hr.modules.notification.mapper.NotificationSendLogMapper;
import com.flowora.hr.modules.notification.mapper.NotificationTemplateMapper;
import com.flowora.hr.modules.notification.service.NotificationApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationController.class)
@Import(SecurityConfig.class)
class NotificationControllerMvcTests {
    @Autowired private MockMvc mvc;
    @MockitoBean private CurrentUserProvider users;
    @MockitoBean private NotificationMessageMapper messages;
    @MockitoBean private NotificationTemplateMapper templates;
    @MockitoBean private NotificationSendLogMapper logs;
    @MockitoBean private NotificationApplicationService sender;
    @MockitoBean private PermissionGuard permissions;

    @Test
    @WithMockUser(username = "employee-10")
    void blocksTemplateManagementWithoutNotificationAdminPermission() throws Exception {
        doThrow(new BusinessException(ErrorCodes.FORBIDDEN, "缺少权限: notify:template:manage"))
                .when(permissions).require("notify:template:manage");

        mvc.perform(get("/api/admin/notifications/templates"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCodes.FORBIDDEN));

        verifyNoInteractions(templates);
    }
}
