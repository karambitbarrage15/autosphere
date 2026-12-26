package com.autosphere.diagnostics;

import org.jspecify.annotations.NonNull;

/**
 * Threshold and hysteresis configuration for {@link VehicleAlertEvaluator}.
 * Hysteresis bands prevent alert flickering when telemetry hovers near a threshold.
 */
public final class DiagnosticThresholds {
    public final double tireCautionPsi;
    public final double tireCriticalPsi;
    public final double tireClearPsi;
    public final double motorTempCautionC;
    public final double motorTempCriticalC;
    public final double motorTempClearC;
    public final int lowSocCautionPct;
    public final int lowSocCriticalPct;
    public final int lowSocClearPct;
    public final double doorMovingSpeedKmh;
    public final double valetSpeedLimitKmh;

    public DiagnosticThresholds(
            double tireCautionPsi,
            double tireCriticalPsi,
            double tireClearPsi,
            double motorTempCautionC,
            double motorTempCriticalC,
            double motorTempClearC,
            int lowSocCautionPct,
            int lowSocCriticalPct,
            int lowSocClearPct,
            double doorMovingSpeedKmh,
            double valetSpeedLimitKmh
    ) {
        this.tireCautionPsi = tireCautionPsi;
        this.tireCriticalPsi = tireCriticalPsi;
        this.tireClearPsi = tireClearPsi;
        this.motorTempCautionC = motorTempCautionC;
        this.motorTempCriticalC = motorTempCriticalC;
        this.motorTempClearC = motorTempClearC;
        this.lowSocCautionPct = lowSocCautionPct;
        this.lowSocCriticalPct = lowSocCriticalPct;
        this.lowSocClearPct = lowSocClearPct;
        this.doorMovingSpeedKmh = doorMovingSpeedKmh;
        this.valetSpeedLimitKmh = valetSpeedLimitKmh;
    }

    @NonNull
    public static DiagnosticThresholds evDefaults() {
        return new DiagnosticThresholds(
                28.0,   // tireCautionPsi
                24.0,   // tireCriticalPsi
                29.5,   // tireClearPsi (+1.5 PSI hysteresis)
                95.0,   // motorTempCautionC
                108.0,  // motorTempCriticalC
                90.0,   // motorTempClearC (-5°C hysteresis)
                20,     // lowSocCautionPct
                10,     // lowSocCriticalPct
                23,     // lowSocClearPct (+3% hysteresis)
                5.0,    // doorMovingSpeedKmh
                60.0    // valetSpeedLimitKmh
        );
    }
}
