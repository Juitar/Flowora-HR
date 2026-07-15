package com.flowora.hr.modules.organization.enums;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PositionSequenceTest {
    @Test
    void acceptsRangeInsideSequenceBoundary() {
        assertDoesNotThrow(() -> PositionSequence.P.validateLevelRange("P3-P7"));
        assertDoesNotThrow(() -> PositionSequence.M.validateLevelRange("M1-M5"));
    }

    @Test
    void rejectsMixedOrOutOfBoundaryRange() {
        BusinessException mixed = assertThrows(BusinessException.class,
                () -> PositionSequence.P.validateLevelRange("M1-M3"));
        assertEquals(OrganizationErrorCode.POSITION_LEVEL_RANGE_INVALID, mixed.getCode());

        BusinessException overflow = assertThrows(BusinessException.class,
                () -> PositionSequence.S.validateLevelRange("S1-S6"));
        assertEquals(OrganizationErrorCode.POSITION_LEVEL_RANGE_INVALID, overflow.getCode());

        BusinessException numericOverflow = assertThrows(BusinessException.class,
                () -> PositionSequence.P.validateLevelRange("P1-P999999999999999999999"));
        assertEquals(OrganizationErrorCode.POSITION_LEVEL_RANGE_INVALID, numericOverflow.getCode());
    }

    @Test
    void rejectsUnknownSequence() {
        BusinessException exception = assertThrows(BusinessException.class, () -> PositionSequence.parse("X"));
        assertEquals(OrganizationErrorCode.POSITION_SEQUENCE_INVALID, exception.getCode());
    }
}
