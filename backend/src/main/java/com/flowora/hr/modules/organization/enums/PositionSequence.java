package com.flowora.hr.modules.organization.enums;

import com.flowora.hr.common.exception.BusinessException;
import com.flowora.hr.modules.organization.constant.OrganizationErrorCode;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public enum PositionSequence {
    M(1, 5),
    P(1, 10),
    S(1, 5);

    private static final Pattern LEVEL_RANGE = Pattern.compile("^([MPS])(\\d+)-([MPS])(\\d+)$");
    private static final Pattern LEVEL = Pattern.compile("^([MPS])(\\d+)$");
    private final int minLevel;
    private final int maxLevel;

    PositionSequence(int minLevel, int maxLevel) {
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
    }

    public static PositionSequence parse(String value) {
        try {
            return PositionSequence.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new BusinessException(OrganizationErrorCode.POSITION_SEQUENCE_INVALID, "职位序列无效");
        }
    }

    public void validateLevelRange(String value) {
        Matcher matcher = LEVEL_RANGE.matcher(value == null ? "" : value);
        if (!matcher.matches()
                || !name().equals(matcher.group(1))
                || !name().equals(matcher.group(3))) {
            throw invalidRange();
        }
        int start;
        int end;
        try {
            start = Integer.parseInt(matcher.group(2));
            end = Integer.parseInt(matcher.group(4));
        } catch (NumberFormatException exception) {
            throw invalidRange();
        }
        if (start < minLevel || end > maxLevel || start > end) {
            throw invalidRange();
        }
    }

    /**
     * Checks whether an employee's persisted job level belongs to this position's configured range.
     */
    public boolean containsLevel(String levelRange, String jobLevel) {
        validateLevelRange(levelRange);
        Matcher range = LEVEL_RANGE.matcher(levelRange);
        Matcher level = LEVEL.matcher(jobLevel == null ? "" : jobLevel);
        if (!range.matches() || !level.matches() || !name().equals(level.group(1))) {
            return false;
        }
        try {
            int start = Integer.parseInt(range.group(2));
            int end = Integer.parseInt(range.group(4));
            int value = Integer.parseInt(level.group(2));
            return value >= start && value <= end;
        } catch (NumberFormatException exception) {
            return false;
        }
    }

    private BusinessException invalidRange() {
        return new BusinessException(OrganizationErrorCode.POSITION_LEVEL_RANGE_INVALID, "职级范围与序列不匹配");
    }
}
