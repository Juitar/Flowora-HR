package com.flowora.hr.modules.report.service;

import com.flowora.hr.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReportExportTaskStateMachineTests {
    private final ReportExportTaskStateMachine stateMachine = new ReportExportTaskStateMachine();

    @Test
    void followsDocumentedOneWayTransitions() {
        assertEquals("RUNNING", stateMachine.transition("PENDING", "START"));
        assertEquals("SUCCESS", stateMachine.transition("RUNNING", "SUCCEED"));
        assertEquals("FAILED", stateMachine.transition("RUNNING", "FAIL"));
        assertEquals("RUNNING", stateMachine.transition("FAILED", "RETRY"));
        assertEquals("EXPIRED", stateMachine.transition("SUCCESS", "EXPIRE"));
    }

    @Test
    void rejectsUndocumentedTransitions() {
        assertThrows(BusinessException.class, () -> stateMachine.transition("SUCCESS", "RETRY"));
        assertThrows(BusinessException.class, () -> stateMachine.transition("EXPIRED", "START"));
    }
}
