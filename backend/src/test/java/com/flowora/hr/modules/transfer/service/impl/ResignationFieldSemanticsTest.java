package com.flowora.hr.modules.transfer.service.impl;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResignationFieldSemanticsTest {
    @Test
    void keepsRecordsUsingTheCorrectContractUnchanged() {
        var fields = ResignationFieldSemantics.normalize("FAMILY", "VOLUNTARY");

        assertThat(fields.resignReason()).isEqualTo("FAMILY");
        assertThat(fields.resignType()).isEqualTo("VOLUNTARY");
    }

    @Test
    void convertsLegacyRecordsThatStoredTheTypeInResignReason() {
        var fields = ResignationFieldSemantics.normalize("INVOLUNTARY", "REGULARIZATION_FAILED");

        assertThat(fields.resignReason()).isEqualTo("REGULARIZATION_FAILED");
        assertThat(fields.resignType()).isEqualTo("INVOLUNTARY");
    }
}
