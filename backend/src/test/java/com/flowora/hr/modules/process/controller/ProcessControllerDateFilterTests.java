package com.flowora.hr.modules.process.controller;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.modules.process.model.ProcessErrorCode;
import com.flowora.hr.modules.process.service.ProcessApplicationService;
import com.flowora.hr.modules.process.service.ProcessDefinitionQueryService;
import com.flowora.hr.modules.process.service.ProcessStatisticsService;
import com.flowora.hr.modules.process.vo.PageVO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class ProcessControllerDateFilterTests {
    private final ProcessApplicationService processes = mock(ProcessApplicationService.class);
    private final ProcessController controller = new ProcessController(processes,
            mock(ProcessDefinitionQueryService.class), mock(ProcessStatisticsService.class));
    private final AuthPrincipal principal = new AuthPrincipal(
            10L, 20L, "E20", "测试用户", 1, List.of("EMPLOYEE"), Set.of("process:instance:view"));

    @Test
    void convertsInclusiveDatesToHalfOpenSubmittedWindow() {
        when(processes.myPending(anyLong(), anyLong(), any(), any(), any(), any(), any()))
                .thenReturn(new PageVO<>(0, 1, 20, List.of()));

        controller.pending(1, 20, null, null, "2026-07-01", "2026-07-16", principal);

        verify(processes).myPending(1, 20, null, null,
                LocalDateTime.of(2026, 7, 1, 0, 0),
                LocalDateTime.of(2026, 7, 17, 0, 0), principal);
    }

    @Test
    void allowsOneSidedAndBlankDateFilters() {
        when(processes.myInstances(anyLong(), anyLong(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageVO<>(0, 1, 20, List.of()));

        controller.myInstances(1, 20, null, null, null, " ", "2026-07-16", principal);

        verify(processes).myInstances(1, 20, null, null, null, null,
                LocalDateTime.of(2026, 7, 17, 0, 0), principal);
    }

    @Test
    void rejectsMalformedOrReversedDateRanges() {
        assertInvalid(() -> controller.completed(1, 20, null, null, null,
                "2026/07/01", "2026-07-16", principal));
        assertInvalid(() -> controller.pending(1, 20, null, null,
                "2026-07-17", "2026-07-16", principal));

        verifyNoInteractions(processes);
    }

    private void assertInvalid(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOfSatisfying(BusinessException.class, exception -> {
                    assertThat(exception.getCode()).isEqualTo(ProcessErrorCode.QUERY_DATE_RANGE_INVALID);
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                });
    }
}
