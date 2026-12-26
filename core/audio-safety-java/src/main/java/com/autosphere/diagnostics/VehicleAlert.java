package com.autosphere.diagnostics;

import org.jspecify.annotations.NonNull;

import java.util.Objects;

/** Immutable simulated vehicle alert produced by {@link VehicleAlertEvaluator}. */
public final class VehicleAlert {
    private final @NonNull String code;
    private final @NonNull AlertSeverity severity;
    private final @NonNull String messageKey;
    private final double measuredValue;
    private final double thresholdValue;

    public VehicleAlert(
            @NonNull String code,
            @NonNull AlertSeverity severity,
            @NonNull String messageKey,
            double measuredValue,
            double thresholdValue
    ) {
        this.code = Objects.requireNonNull(code, "code must not be null");
        this.severity = Objects.requireNonNull(severity, "severity must not be null");
        this.messageKey = Objects.requireNonNull(messageKey, "messageKey must not be null");
        this.measuredValue = measuredValue;
        this.thresholdValue = thresholdValue;
    }

    @NonNull
    public String getCode() {
        return code;
    }

    @NonNull
    public AlertSeverity getSeverity() {
        return severity;
    }

    @NonNull
    public String getMessageKey() {
        return messageKey;
    }

    public double getMeasuredValue() {
        return measuredValue;
    }

    public double getThresholdValue() {
        return thresholdValue;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof VehicleAlert that)) {
            return false;
        }
        return code.equals(that.code)
                && severity == that.severity
                && Double.compare(that.measuredValue, measuredValue) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, severity, measuredValue);
    }

    @Override
    public String toString() {
        return String.format("%s[%s] val=%.1f thresh=%.1f", code, severity, measuredValue, thresholdValue);
    }
}
