package com.flowora.hr.modules.salary.service;

import com.flowora.hr.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SalaryBatchStateMachineTests {
    private final SalaryBatchStateMachine machine = new SalaryBatchStateMachine();

    @Test
    void followsDocumentedCalculationAndPaymentFlow() {
        assertEquals("CALCULATING", machine.transition("DRAFT", "START_CALCULATION"));
        assertEquals("CALCULATED", machine.transition("CALCULATING", "CALCULATION_SUCCESS"));
        assertEquals("APPROVING", machine.transition("CALCULATED", "SUBMIT"));
        assertEquals("APPROVED", machine.transition("APPROVING", "APPROVE"));
        assertEquals("PUBLISHED", machine.transition("APPROVED", "PUBLISH"));
        assertEquals("PAID", machine.transition("PUBLISHED", "MARK_PAID"));
        assertEquals("LOCKED", machine.transition("PAID", "ARCHIVE"));
    }

    @Test
    void preservesOriginalApprovalResultWhileMappingBusinessStatus() {
        assertEquals("REJECT", machine.approvalEvent("CANCELLED"));
        assertEquals("REJECTED", machine.transition("APPROVING", machine.approvalEvent("TERMINATED")));
    }

    @Test
    void rejectsIllegalTransition() {
        assertThrows(BusinessException.class, () -> machine.transition("LOCKED", "ADJUST"));
    }

    @Test
    void allowsCancellationOnlyBeforeTheBatchBecomesFormal() {
        for (String status : new String[]{"DRAFT", "FAILED", "BLOCKED", "CALCULATED", "REJECTED"}) {
            assertEquals("CANCELED", machine.transition(status, "CANCEL"));
        }
        for (String status : new String[]{"CALCULATING", "RETRYING", "APPROVING", "APPROVED",
                "PUBLISHED", "PAID", "LOCKED", "CANCELED"}) {
            assertThrows(BusinessException.class, () -> machine.transition(status, "CANCEL"));
        }
    }
}
