package com.flowora.hr.modules.profile;

import com.flowora.hr.common.config.SecurityConfig;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.exception.ErrorCodes;
import com.flowora.hr.common.security.PermissionGuard;
import com.flowora.hr.modules.profile.controller.ProfileController;
import com.flowora.hr.modules.profile.service.ProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.LinkedHashMap;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProfileController.class)
@Import(SecurityConfig.class)
class ProfileControllerMvcTests {
    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ProfileService profiles;

    @MockitoBean
    private PermissionGuard permissions;

    @Test
    void rejectsAnonymousProfileRequest() throws Exception {
        mvc.perform(get("/api/profile/me"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "employee-10")
    void returnsCurrentUsersProfileWithoutAcceptingAnEmployeeIdentifier() throws Exception {
        when(profiles.profile()).thenReturn(Map.of("employeeId", 100L));

        mvc.perform(get("/api/profile/me").param("employeeId", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.employeeId").value(100));

        verify(profiles).profile();
    }

    @Test
    @WithMockUser(username = "employee-10")
    void returnsBusinessErrorForLockedProfileFields() throws Exception {
        doThrow(new BusinessException(ErrorCodes.FORBIDDEN, "包含不可修改字段"))
                .when(profiles).updateEditable(anyMap(), eq(1));

        mvc.perform(put("/api/profile/me/editable-info")
                        .param("version", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"departmentId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(ErrorCodes.FORBIDDEN));
    }

    @Test
    @WithMockUser(username = "employee-10")
    void requiresProfileVersionForEditableUpdates() throws Exception {
        mvc.perform(put("/api/profile/me/editable-info")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"employee@example.com\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "employee-10")
    void returnsANullableMonthlySummaryFromTheProfileAttendanceEndpoint() throws Exception {
        Map<String, Object> attendance = new LinkedHashMap<>();
        attendance.put("month", "2026-07");
        attendance.put("records", java.util.List.of());
        attendance.put("leaveBalances", java.util.List.of());
        attendance.put("leaveRequests", java.util.List.of());
        attendance.put("monthlySummary", null);
        when(profiles.attendance("2026-07")).thenReturn(attendance);

        mvc.perform(get("/api/profile/me/attendance").param("month", "2026-07").param("employeeId", "200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.monthlySummary").doesNotExist());

        verify(profiles).attendance("2026-07");
    }
}
