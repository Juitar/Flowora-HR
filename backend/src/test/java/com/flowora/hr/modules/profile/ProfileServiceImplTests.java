package com.flowora.hr.modules.profile;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.common.security.CurrentUser;
import com.flowora.hr.common.security.CurrentUserProvider;
import com.flowora.hr.modules.profile.entity.SysUserPreference;
import com.flowora.hr.modules.profile.mapper.SysUserPreferenceMapper;
import com.flowora.hr.modules.profile.service.PayslipVerificationService;
import com.flowora.hr.modules.profile.service.ProfileDataFacade;
import com.flowora.hr.modules.profile.service.impl.ProfileServiceImpl;
import com.flowora.hr.modules.system.service.AuditService;
import com.flowora.hr.modules.system.service.LoginLogQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ProfileServiceImplTests {
    private final CurrentUserProvider users = mock(CurrentUserProvider.class);
    private final ProfileDataFacade data = mock(ProfileDataFacade.class);
    private final SysUserPreferenceMapper preferences = mock(SysUserPreferenceMapper.class);
    private final AuditService audit = mock(AuditService.class);
    private final LoginLogQueryService loginLogs = mock(LoginLogQueryService.class);
    private final PayslipVerificationService payslipVerification = mock(PayslipVerificationService.class);
    private ProfileServiceImpl service;

    @BeforeEach
    void setUp() {
        when(users.currentUser()).thenReturn(new CurrentUser(10L, 100L, "employee-10", Set.of("profile:me:view")));
        service = new ProfileServiceImpl(users, data, preferences, audit, loginLogs, payslipVerification);
    }

    @Test
    void readsOnlyTheEmployeeBoundToTheCurrentUser() {
        when(data.profile(100L)).thenReturn(Map.of("employeeId", 100L));

        assertEquals(100L, service.profile().get("employeeId"));
        verify(data).profile(100L);
        verify(data, never()).profile(argThat(id -> !Long.valueOf(100L).equals(id)));
    }

    @Test
    void degradesDashboardWhenADownstreamFacadeFails() {
        when(data.dashboard(100L)).thenThrow(new IllegalStateException("attendance unavailable"));

        Map<String, Object> dashboard = service.dashboard();

        assertEquals(java.util.List.of("dashboard"), dashboard.get("degradedCards"));
    }

    @Test
    void blocksPayslipUntilSecondFactorVerificationSucceeds() {
        when(payslipVerification.isVerified(10L, 8L)).thenReturn(false);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.payslip(8L));

        assertTrue(exception.getMessage().contains("二次验证"));
        verifyNoInteractions(data, audit);
    }

    @Test
    void readsVerifiedPayslipForTheBoundEmployeeAndAuditsIt() {
        when(payslipVerification.isVerified(10L, 8L)).thenReturn(true);
        when(data.payslip(100L, 8L)).thenReturn(Optional.of(Map.of("id", 8L, "status", "PUBLISHED")));

        assertEquals("PUBLISHED", service.payslip(8L).get("status"));
        verify(data).payslip(100L, 8L);
        verify(audit).record(argThat(event -> "VIEW_PAYSLIP".equals(event.operation()) && Long.valueOf(10L).equals(event.operatorUserId())));
    }

    @Test
    void rejectsLockedFieldsBeforeCallingEmployeeModule() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.updateEditable(Map.of("departmentId", 2L), 1));

        assertTrue(exception.getMessage().contains("不可修改"));
        verify(data, never()).updateEditableInfo(anyLong(), anyMap(), any());
    }

    @Test
    void rejectsStalePreferenceVersion() {
        SysUserPreference stored = new SysUserPreference();
        stored.setUserId(10L); stored.setVersion(2); stored.setIsDeleted(0);
        SysUserPreference request = new SysUserPreference();
        request.setVersion(1);
        when(preferences.selectOne(any())).thenReturn(stored);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.preference(request));

        assertTrue(exception.getMessage().contains("已被更新"));
        verify(preferences, never()).updateById(any(SysUserPreference.class));
    }
}
