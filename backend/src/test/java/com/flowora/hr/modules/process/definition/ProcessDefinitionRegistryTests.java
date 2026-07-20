package com.flowora.hr.modules.process.definition;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.process.dto.ProcessRoutingContext;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProcessDefinitionRegistryTests {
    private final ProcessDefinitionRegistry definitions = new ProcessDefinitionRegistry();

    @Test
    void addsCeoOnlyForLeaveLongerThanFifteenDays() {
        var standard = definitions.require("LEAVE_APPROVAL",
                new ProcessRoutingContext("ANNUAL", BigDecimal.valueOf(15), null, null));
        var longLeave = definitions.require("LEAVE_APPROVAL",
                new ProcessRoutingContext("ANNUAL", BigDecimal.valueOf(15.5), null, null));

        assertThat(standard.nodes()).extracting(ApprovalNodeDefinition::key)
                .containsExactly("DIRECT_MANAGER");
        assertThat(longLeave.nodes()).extracting(ApprovalNodeDefinition::key)
                .containsExactly("DIRECT_MANAGER", "CEO_REVIEW");
        assertThat(definitions.restore("LEAVE_APPROVAL", "DIRECT_MANAGER,CEO_REVIEW").nodes())
                .extracting(ApprovalNodeDefinition::key)
                .containsExactly("DIRECT_MANAGER", "CEO_REVIEW");
    }

    @Test
    void rejectsLeaveWithoutDurationInsteadOfGuessingTheRoute() {
        assertThatThrownBy(() -> definitions.require("LEAVE_APPROVAL",
                new ProcessRoutingContext("ANNUAL", null, null, null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void rejectsRouteSnapshotThatDoesNotMatchThePublishedDefinition() {
        assertThatThrownBy(() -> definitions.restore(
                "LEAVE_APPROVAL", "DIRECT_MANAGER,SELF_SELECTED_APPROVER"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void endsNewResignationRoutesWithHrButRestoresLegacyCeoSnapshots() {
        assertThat(definitions.require("RESIGN_APPROVAL").nodes())
                .extracting(ApprovalNodeDefinition::key)
                .containsExactly("DIRECT_MANAGER", "HR_REVIEW");
        assertThat(definitions.require("RESIGNATION").nodes())
                .extracting(ApprovalNodeDefinition::key)
                .containsExactly("DIRECT_MANAGER", "HR_REVIEW");

        assertThat(definitions.restore("RESIGN_APPROVAL",
                "DIRECT_MANAGER,HR_REVIEW,CEO_REVIEW").nodes())
                .extracting(ApprovalNodeDefinition::key)
                .containsExactly("DIRECT_MANAGER", "HR_REVIEW", "CEO_REVIEW");
        assertThat(definitions.restore("RESIGNATION",
                "DIRECT_MANAGER,HR_REVIEW,CEO_REVIEW").nodes())
                .extracting(ApprovalNodeDefinition::key)
                .containsExactly("DIRECT_MANAGER", "HR_REVIEW", "CEO_REVIEW");
    }
}
