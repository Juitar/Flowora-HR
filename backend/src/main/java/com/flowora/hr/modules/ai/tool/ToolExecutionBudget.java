package com.flowora.hr.modules.ai.tool;

import java.time.Duration;

public final class ToolExecutionBudget {
    public static final int MAX_ROUNDS = 2;
    public static final int MAX_CALLS = 3;
    public static final Duration PER_CALL_TIMEOUT = Duration.ofSeconds(3);
    public static final Duration TOTAL_TIMEOUT = Duration.ofSeconds(6);

    private final int maxRounds;
    private final int maxCalls;
    private final Duration perCallTimeout;
    private final long deadlineNanos;
    private int rounds;
    private int calls;

    public ToolExecutionBudget() {
        this(MAX_ROUNDS, MAX_CALLS, PER_CALL_TIMEOUT, TOTAL_TIMEOUT);
    }

    public ToolExecutionBudget(int maxRounds, int maxCalls, Duration perCallTimeout, Duration totalTimeout) {
        this.maxRounds = maxRounds;
        this.maxCalls = maxCalls;
        this.perCallTimeout = perCallTimeout;
        this.deadlineNanos = System.nanoTime() + totalTimeout.toNanos();
    }

    public synchronized void beginRound() {
        if (++rounds > maxRounds || remainingNanos() <= 0) throw new BudgetExceededException();
    }

    public synchronized Duration reserveCall() {
        return reserveCall(perCallTimeout);
    }

    public synchronized Duration reserveCall(Duration requestedTimeout) {
        if (rounds == 0 || ++calls > maxCalls) throw new BudgetExceededException();
        long remaining = remainingNanos();
        if (remaining <= 0) throw new BudgetExceededException();
        Duration requested = requestedTimeout == null || requestedTimeout.isNegative() || requestedTimeout.isZero()
                ? perCallTimeout : requestedTimeout;
        return Duration.ofNanos(Math.min(requested.toNanos(), remaining));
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
