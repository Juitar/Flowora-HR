package com.flowora.hr.modules.transfer.constant;

/** Stable contract type values shared by onboarding clients and the API. */
public final class OnboardingContractType {
    public static final int FIXED_TERM = 1;
    public static final int OPEN_ENDED = 2;
    public static final int TASK_BASED = 3;

    private OnboardingContractType() {
    }

    public static boolean isSupported(Integer value) {
        return value != null && value >= FIXED_TERM && value <= TASK_BASED;
    }
}
