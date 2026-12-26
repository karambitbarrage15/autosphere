package com.autosphere.diagnostics;

import org.jspecify.annotations.NonNull;

import java.util.Objects;

/**
 * Simulated CAN/VHAL-style telemetry frame shown in the Diagnostics Inspector.
 * Clearly labeled as illustrative simulated data (not live vehicle bus traffic).
 */
public final class CanSignalFrame {
    private final int arbitrationId;
    private final @NonNull String signalName;
    private final @NonNull String formattedValue;
    private final @NonNull String unit;
    private final @NonNull String hexPayload;
    private final double updateHz;

    public CanSignalFrame(
            int arbitrationId,
            @NonNull String signalName,
            @NonNull String formattedValue,
            @NonNull String unit,
            @NonNull String hexPayload,
            double updateHz
    ) {
        this.arbitrationId = arbitrationId;
        this.signalName = Objects.requireNonNull(signalName, "signalName must not be null");
        this.formattedValue = Objects.requireNonNull(formattedValue, "formattedValue must not be null");
        this.unit = Objects.requireNonNull(unit, "unit must not be null");
        this.hexPayload = Objects.requireNonNull(hexPayload, "hexPayload must not be null");
        this.updateHz = updateHz;
    }

    public int getArbitrationId() {
        return arbitrationId;
    }

    @NonNull
    public String getArbitrationIdHex() {
        return String.format("0x%03X", arbitrationId);
    }

    @NonNull
    public String getSignalName() {
        return signalName;
    }

    @NonNull
    public String getFormattedValue() {
        return formattedValue;
    }

    @NonNull
    public String getUnit() {
        return unit;
    }

    @NonNull
    public String getHexPayload() {
        return hexPayload;
    }

    public double getUpdateHz() {
        return updateHz;
    }
}
