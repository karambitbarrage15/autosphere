package com.autosphere.diagnostics;

import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Pure-Java evaluator turning simulated vehicle telemetry into prioritized {@link VehicleAlert}s.
 * Applies hysteresis via {@code previouslyActiveCodes} so warnings do not chatter near thresholds.
 */
public final class VehicleAlertEvaluator {

    public static final String CODE_TPMS_FL = "TPMS_FL_LOW";
    public static final String CODE_TPMS_FR = "TPMS_FR_LOW";
    public static final String CODE_TPMS_RL = "TPMS_RL_LOW";
    public static final String CODE_TPMS_RR = "TPMS_RR_LOW";
    public static final String CODE_MOTOR_TEMP = "MOTOR_TEMP_HIGH";
    public static final String CODE_LOW_SOC = "HV_BATTERY_LOW";
    public static final String CODE_DOOR_MOVING = "DOOR_OPEN_MOVING";
    public static final String CODE_VALET_SPEED = "VALET_SPEED_EXCEEDED";

    @NonNull
    public List<VehicleAlert> evaluate(
            double speedKmh,
            double flPsi,
            double frPsi,
            double rlPsi,
            double rrPsi,
            double motorTempC,
            int batterySocPct,
            boolean anyDoorOpen,
            boolean valetModeActive,
            @NonNull DiagnosticThresholds thresholds,
            @NonNull Set<String> previouslyActiveCodes
    ) {
        Objects.requireNonNull(thresholds, "thresholds must not be null");
        Objects.requireNonNull(previouslyActiveCodes, "previouslyActiveCodes must not be null");

        List<VehicleAlert> alerts = new ArrayList<>();
        double safeSpeed = sanitize(speedKmh);

        evaluateTire(alerts, CODE_TPMS_FL, "alert_tpms_fl", flPsi, thresholds, previouslyActiveCodes);
        evaluateTire(alerts, CODE_TPMS_FR, "alert_tpms_fr", frPsi, thresholds, previouslyActiveCodes);
        evaluateTire(alerts, CODE_TPMS_RL, "alert_tpms_rl", rlPsi, thresholds, previouslyActiveCodes);
        evaluateTire(alerts, CODE_TPMS_RR, "alert_tpms_rr", rrPsi, thresholds, previouslyActiveCodes);
        evaluateMotorTemp(alerts, sanitize(motorTempC), thresholds, previouslyActiveCodes);
        evaluateBatterySoc(alerts, batterySocPct, thresholds, previouslyActiveCodes);

        if (anyDoorOpen && safeSpeed > thresholds.doorMovingSpeedKmh) {
            alerts.add(new VehicleAlert(
                    CODE_DOOR_MOVING,
                    AlertSeverity.CRITICAL,
                    "alert_door_open_moving",
                    safeSpeed,
                    thresholds.doorMovingSpeedKmh
            ));
        }
        if (valetModeActive && safeSpeed > thresholds.valetSpeedLimitKmh) {
            alerts.add(new VehicleAlert(
                    CODE_VALET_SPEED,
                    AlertSeverity.CAUTION,
                    "alert_valet_speed",
                    safeSpeed,
                    thresholds.valetSpeedLimitKmh
            ));
        }

        alerts.sort(Comparator.comparingInt((VehicleAlert a) -> a.getSeverity().getRank()).reversed());
        return alerts;
    }

    private void evaluateTire(
            List<VehicleAlert> out,
            String code,
            String messageKey,
            double psi,
            DiagnosticThresholds t,
            Set<String> active
    ) {
        double safePsi = sanitize(psi);
        if (safePsi < t.tireCriticalPsi) {
            out.add(new VehicleAlert(code, AlertSeverity.CRITICAL, messageKey, safePsi, t.tireCriticalPsi));
            return;
        }
        boolean wasActive = active.contains(code);
        boolean breached = wasActive ? safePsi < t.tireClearPsi : safePsi < t.tireCautionPsi;
        if (breached) {
            out.add(new VehicleAlert(code, AlertSeverity.CAUTION, messageKey, safePsi, t.tireCautionPsi));
        }
    }

    private void evaluateMotorTemp(
            List<VehicleAlert> out,
            double tempC,
            DiagnosticThresholds t,
            Set<String> active
    ) {
        if (tempC >= t.motorTempCriticalC) {
            out.add(new VehicleAlert(CODE_MOTOR_TEMP, AlertSeverity.CRITICAL, "alert_motor_temp", tempC, t.motorTempCriticalC));
            return;
        }
        boolean wasActive = active.contains(CODE_MOTOR_TEMP);
        boolean breached = wasActive ? tempC > t.motorTempClearC : tempC >= t.motorTempCautionC;
        if (breached) {
            out.add(new VehicleAlert(CODE_MOTOR_TEMP, AlertSeverity.CAUTION, "alert_motor_temp", tempC, t.motorTempCautionC));
        }
    }

    private void evaluateBatterySoc(
            List<VehicleAlert> out,
            int socPct,
            DiagnosticThresholds t,
            Set<String> active
    ) {
        int safeSoc = Math.max(0, Math.min(100, socPct));
        if (safeSoc <= t.lowSocCriticalPct) {
            out.add(new VehicleAlert(CODE_LOW_SOC, AlertSeverity.CRITICAL, "alert_low_soc", safeSoc, t.lowSocCriticalPct));
            return;
        }
        boolean wasActive = active.contains(CODE_LOW_SOC);
        boolean breached = wasActive ? safeSoc < t.lowSocClearPct : safeSoc <= t.lowSocCautionPct;
        if (breached) {
            out.add(new VehicleAlert(CODE_LOW_SOC, AlertSeverity.CAUTION, "alert_low_soc", safeSoc, t.lowSocCautionPct));
        }
    }

    private static double sanitize(double value) {
        return (Double.isNaN(value) || Double.isInfinite(value)) ? 0.0 : value;
    }
}
