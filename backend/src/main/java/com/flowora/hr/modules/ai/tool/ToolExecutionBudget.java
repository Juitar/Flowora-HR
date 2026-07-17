package com.flowora.hr.modules.ai.tool;

import java.time.Duration;

public final class ToolExecutionBudget {
    public static final int MAX_ROUNDS = 2;
    public static final int MAX_CALLS = 3;
    public static final Duration PER_CALL_TIMEOUT = Duration.ofSeconds(3);
    public static final Duration TOTAL_TIMEOUT = Duration.ofSeconds(6);

    private final long deadlineNanos = System.nanoTime() + TOTAL_TIMEOUT.toNanos();
    private int rounds;
    private int calls;

    public synchronized void beginRound() {
        if (++rounds > MAX_ROUNDS || remainingNanos() <= 0) throw new BudgetExceededException();
    }

    public synchronized Duration reserveCall() {
        if (rounds == 0 || ++calls > MAX_CALLS) throw new BudgetExceededException();
        long remaining = remainingNanos();
        if (remaining <= 0) throw new BudgetExceededException();
        return Duration.ofNanos(Math.min(PER_CALL_TIMEOUT.toNanos(), remaining));
    }

    private long remainingNanos() {
        return deadlineNanos - System.nanoTime();
    }

    public static final class BudgetExceededException extends RuntimeException {
        public BudgetExceededException() {
            super("TOOL_BUDGET_EXCEEDED");
        }
    }
}
