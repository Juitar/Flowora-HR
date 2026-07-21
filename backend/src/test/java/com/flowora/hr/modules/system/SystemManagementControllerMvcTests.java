package com.flowora.hr.modules.system;

import com.flowora.hr.common.config.SecurityConfig;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.modules.system.controller.SystemManagementController;
import com.flowora.hr.modules.system.controller.SystemApiModels;
import com.flowora.hr.modules.system.entity.SysLoginLog;
import com.flowora.hr.modules.system.mapper.*;
import com.flowora.hr.modules.system.service.DictionaryQueryService;
import com.flowora.hr.modules.system.service.SystemConfigService;
import com.flowora.hr.modules.system.service.SystemJobService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SystemManagementController.class)
@Import(SecurityConfig.class)
class SystemManagementControllerMvcTests {
    @Autowired private MockMvc mvc;
    @MockitoBean private SystemConfigService configs;
    @MockitoBean private DictionaryQueryService dictionaries;
    @MockitoBean private SystemAuditLogMapper auditMapper;
    @MockitoBean private SysJobMapper jobMapper;
    @MockitoBean private SysJobLogMapper jobLogMapper;
    @MockitoBean private SystemLoginLogMapper loginLogMapper;
    @MockitoBean private SysDictTypeMapper dictTypeMapper;
    @MockitoBean private SysDictItemMapper dictItemMapper;
    @MockitoBean private SystemJobService jobs;
    @MockitoBean private PermissionGuard permissions;

    @Test
    @WithMockUser(username = "employee-10")
    void blocksSystemConfigurationForNonAdministrators() throws Exception {
        doThrow(new BusinessException(ErrorCodes.FORBIDDEN, "缺少权限: sys:param:manage"))
                .when(permissions).require("sys:param:manage");

        mvc.perform(get("/api/admin/system/configs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCodes.FORBIDDEN));

        verifyNoInteractions(configs);
    }

    @Test
    void exposesEmployeeNumberForLoginLogs() {
        SysLoginLog loginLog = new SysLoginLog();
        loginLog.setId(9L);
        loginLog.setEmployeeNo("E20260001");

        SystemApiModels.LoginLogView result = SystemApiModels.login(loginLog);

        assertEquals("E20260001", result.employeeNo());
    }
}
