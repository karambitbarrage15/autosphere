package com.autosphere.diagnostics;

/** Severity ranking for simulated vehicle alerts and warning chimes. */
public enum AlertSeverity {
    INFO(1),
    CAUTION(2),
    CRITICAL(3);

    private final int rank;

    AlertSeverity(int rank) {
        this.rank = rank;
    }

    public int getRank() {
        return rank;
    }

    public boolean triggersSafetyChime() {
        return this == CAUTION || this == CRITICAL;
    }
}
