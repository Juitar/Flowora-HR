package com.flowora.hr.modules.process.controller;

import com.flowora.hr.modules.auth.model.AuthPrincipal;
import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.service.ProcessApplicationService;
import com.flowora.hr.modules.process.service.ProcessDefinitionQueryService;
import com.flowora.hr.modules.process.service.ProcessStatisticsService;
import com.flowora.hr.modules.process.vo.ProcessStatisticsSummaryVO;
import com.flowora.hr.modules.process.vo.ProcessStatisticsTrendVO;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class ProcessStatisticsControllerTests {
    @Test
    void protectsBothCurrentUserStatisticsEndpoints() throws NoSuchMethodException {
        var summary = ProcessController.class.getMethod(
                "statisticsSummary", String.class, AuthPrincipal.class);
        var trend = ProcessController.class.getMethod(
                "statisticsTrend", String.class, AuthPrincipal.class);

        assertThat(summary.getAnnotation(GetMapping.class).value())
                .containsExactly("/statistics/summary");
        assertThat(trend.getAnnotation(GetMapping.class).value())
                .containsExactly("/statistics/trend");
        assertThat(summary.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('process:task:list')");
        assertThat(trend.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('process:task:list')");
    }

    @Test
    void publicStatisticsResponsesDoNotExposeUserOrEmployeeIds() {
        var summaryFields = Arrays.stream(ProcessStatisticsSummaryVO.class.getRecordComponents())
                .map(component -> component.getName())
                .toList();
        var trendFields = Arrays.stream(ProcessStatisticsTrendVO.class.getRecordComponents())
                .map(component -> component.getName())
                .toList();

        assertThat(summaryFields).doesNotContain("userId", "employeeId");
        assertThat(trendFields).doesNotContain("userId", "employeeId");
    }

    @Test
    void rejectsNonNumericPeriodsAsAStatisticsBusinessError() {
        ProcessController controller = new ProcessController(
                mock(ProcessApplicationService.class),
                mock(ProcessDefinitionQueryService.class),
                mock(ProcessStatisticsService.class));

        assertThatThrownBy(() -> controller.statisticsSummary("thirty", null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("整数");
    }
}
