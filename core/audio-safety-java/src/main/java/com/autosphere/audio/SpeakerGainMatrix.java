package com.autosphere.audio;

import org.jspecify.annotations.NonNull;

import java.util.Objects;

/**
 * Immutable attenuation matrix (in dB) for a 4.1 automotive speaker layout.
 * Values are clamped cleanly to avoid clipping or silent dead-zones.
 */
public final class SpeakerGainMatrix {
    private final double frontLeftDb;
    private final double frontRightDb;
    private final double rearLeftDb;
    private final double rearRightDb;
    private final double subwooferDb;
    private final double stereoBalance; // -1.0 (full left) to +1.0 (full right)
    private final @NonNull EqPreset preset;

    public SpeakerGainMatrix(
            double frontLeftDb,
            double frontRightDb,
            double rearLeftDb,
            double rearRightDb,
            double subwooferDb,
            double stereoBalance,
            @NonNull EqPreset preset
    ) {
        this.frontLeftDb = frontLeftDb;
        this.frontRightDb = frontRightDb;
        this.rearLeftDb = rearLeftDb;
        this.rearRightDb = rearRightDb;
        this.subwooferDb = subwooferDb;
        this.stereoBalance = stereoBalance;
        this.preset = Objects.requireNonNull(preset, "preset must not be null");
    }

    public double getFrontLeftDb() {
        return frontLeftDb;
    }

    public double getFrontRightDb() {
        return frontRightDb;
    }

    public double getRearLeftDb() {
        return rearLeftDb;
    }

    public double getRearRightDb() {
        return rearRightDb;
    }

    public double getSubwooferDb() {
        return subwooferDb;
    }

    public double getStereoBalance() {
        return stereoBalance;
    }

    @NonNull
    public EqPreset getPreset() {
        return preset;
    }

    /** Normalized [0.0, 1.0] left/right linear multipliers for stereo playback panning. */
    public double getLeftChannelLinearGain() {
        return stereoBalance <= 0.0 ? 1.0 : Math.max(0.15, 1.0 - stereoBalance * 0.85);
    }

    public double getRightChannelLinearGain() {
        return stereoBalance >= 0.0 ? 1.0 : Math.max(0.15, 1.0 + stereoBalance * 0.85);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SpeakerGainMatrix that)) {
            return false;
        }
        return Double.compare(that.frontLeftDb, frontLeftDb) == 0
                && Double.compare(that.frontRightDb, frontRightDb) == 0
                && Double.compare(that.rearLeftDb, rearLeftDb) == 0
                && Double.compare(that.rearRightDb, rearRightDb) == 0
                && Double.compare(that.subwooferDb, subwooferDb) == 0
                && Double.compare(that.stereoBalance, stereoBalance) == 0
                && preset == that.preset;
    }

    @Override
    public int hashCode() {
        return Objects.hash(frontLeftDb, frontRightDb, rearLeftDb, rearRightDb, subwooferDb, stereoBalance, preset);
    }

    @Override
    public String toString() {
        return String.format(
                "SpeakerGainMatrix[FL=%.1f, FR=%.1f, RL=%.1f, RR=%.1f, SUB=%.1f dB, bal=%.2f, %s]",
                frontLeftDb, frontRightDb, rearLeftDb, rearRightDb, subwooferDb, stereoBalance, preset
        );
    }
}
