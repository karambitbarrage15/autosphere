package com.autosphere.audio;

import org.jspecify.annotations.NonNull;

import java.util.Objects;

/**
 * Pure-Java acoustic sound-field calculator mapping a normalized cabin focal point
 * (focusX in [-1, 1] left-to-right, focusY in [-1, 1] rear-to-front) to 4.1 speaker gains in dB.
 */
public final class SoundFieldCalculator {
    private static final double MIN_ATTENUATION_DB = -12.0;
    private static final double MAX_BOOST_DB = 3.0;
    private static final double DISTANCE_SLOPE_DB = 5.2;
    private static final double REFERENCE_DISTANCE = Math.sqrt(2.0);

    // Speaker anchor positions in normalized cabin coordinates (x, y)
    private static final double FL_X = -1.0, FL_Y = 1.0;
    private static final double FR_X = 1.0, FR_Y = 1.0;
    private static final double RL_X = -1.0, RL_Y = -1.0;
    private static final double RR_X = 1.0, RR_Y = -1.0;

    @NonNull
    public SpeakerGainMatrix calculate(double focusX, double focusY, @NonNull EqPreset preset) {
        Objects.requireNonNull(preset, "preset must not be null");
        double x = clampNormalized(focusX);
        double y = clampNormalized(focusY);

        double fl = computeSpeakerGainDb(x, y, FL_X, FL_Y);
        double fr = computeSpeakerGainDb(x, y, FR_X, FR_Y);
        double rl = computeSpeakerGainDb(x, y, RL_X, RL_Y);
        double rr = computeSpeakerGainDb(x, y, RR_X, RR_Y);
        double sub = roundTenth(clamp(preset.getSubBiasDb(), -4.0, MAX_BOOST_DB));

        return new SpeakerGainMatrix(fl, fr, rl, rr, sub, roundHundredth(x), preset);
    }

    private double computeSpeakerGainDb(double focusX, double focusY, double speakerX, double speakerY) {
        double dx = focusX - speakerX;
        double dy = focusY - speakerY;
        double distance = Math.hypot(dx, dy);
        double rawDb = (REFERENCE_DISTANCE - distance) * DISTANCE_SLOPE_DB;
        return roundTenth(clamp(rawDb, MIN_ATTENUATION_DB, MAX_BOOST_DB));
    }

    private static double clampNormalized(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.0;
        }
        return clamp(value, -1.0, 1.0);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double roundTenth(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static double roundHundredth(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
