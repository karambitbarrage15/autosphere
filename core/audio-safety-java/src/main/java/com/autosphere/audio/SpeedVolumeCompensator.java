package com.autosphere.audio;

/**
 * Pure-Java Speed-Sensitive Dynamic Volume Compensation (SDVC) calculator.
 * Estimates cabin ambient noise floor (dBA) and computes a smooth, bounded gain boost (dB)
 * as vehicle speed rises to mask tire/wind noise.
 */
public final class SpeedVolumeCompensator {
    private static final double BASE_CABIN_NOISE_DBA = 46.0;
    private static final double MAX_BOOST_DB = 9.0;
    private static final double FULL_SCALE_SPEED_KMH = 140.0;
    private static final double NOISE_SLOPE_DBA_PER_100KMH = 22.0;

    /**
     * Computes gain boost in [0.0, +9.0] dB using a gentle concave curve so
     * low-speed maneuvers stay quiet and highway speeds remain intelligible.
     */
    public double computeGainBoostDb(double speedKmh, double sensitivity0To1) {
        double safeSpeed = sanitizeNonNegative(speedKmh);
        double safeSensitivity = sanitizeUnit(sensitivity0To1);
        if (safeSpeed == 0.0 || safeSensitivity == 0.0) {
            return 0.0;
        }
        double speedRatio = Math.min(1.0, safeSpeed / FULL_SCALE_SPEED_KMH);
        double shapedRatio = Math.pow(speedRatio, 0.85);
        double boost = shapedRatio * MAX_BOOST_DB * safeSensitivity;
        return roundTenth(Math.min(MAX_BOOST_DB, boost));
    }

    /** Estimates cabin road/wind noise floor in dBA for HMI visualization. */
    public double estimateCabinNoiseDba(double speedKmh) {
        double safeSpeed = sanitizeNonNegative(speedKmh);
        double rise = (safeSpeed / 100.0) * NOISE_SLOPE_DBA_PER_100KMH;
        return roundTenth(BASE_CABIN_NOISE_DBA + Math.min(28.0, rise));
    }

    private static double sanitizeNonNegative(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value) || value < 0.0) {
            return 0.0;
        }
        return value;
    }

    private static double sanitizeUnit(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static double roundTenth(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
