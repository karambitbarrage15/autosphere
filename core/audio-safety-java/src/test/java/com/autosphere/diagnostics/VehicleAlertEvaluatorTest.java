package com.autosphere.diagnostics;

import org.junit.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class VehicleAlertEvaluatorTest {
    private final VehicleAlertEvaluator evaluator = new VehicleAlertEvaluator();
    private final DiagnosticThresholds defaults = DiagnosticThresholds.evDefaults();

    @Test
    public void healthyTelemetryProducesZeroAlerts() {
        List<VehicleAlert> alerts = evaluator.evaluate(
                45.0, 33.0, 33.0, 32.5, 32.5, 72.0, 82, false, false, defaults, Collections.emptySet()
        );
        assertTrue(alerts.isEmpty());
    }

    @Test
    public void tirePressureHysteresisPreventsBoundaryFlicker() {
        // Trigger caution below 28.0
        List<VehicleAlert> triggered = evaluator.evaluate(
                60.0, 27.5, 33.0, 33.0, 33.0, 70.0, 80, false, false, defaults, Collections.emptySet()
        );
        assertEquals(1, triggered.size());
        assertEquals(AlertSeverity.CAUTION, triggered.get(0).getSeverity());

        // 28.8 PSI stays active while previously active (< 29.5 clear band)
        List<VehicleAlert> held = evaluator.evaluate(
                60.0, 28.8, 33.0, 33.0, 33.0, 70.0, 80, false, false, defaults,
                Set.of(VehicleAlertEvaluator.CODE_TPMS_FL)
        );
        assertEquals(1, held.size());

        // 29.6 PSI clears caution
        List<VehicleAlert> cleared = evaluator.evaluate(
                60.0, 29.6, 33.0, 33.0, 33.0, 70.0, 80, false, false, defaults,
                Set.of(VehicleAlertEvaluator.CODE_TPMS_FL)
        );
        assertTrue(cleared.isEmpty());
    }

    @Test
    public void criticalDoorOpenAndValetSpeedSortBySeverity() {
        List<VehicleAlert> alerts = evaluator.evaluate(
                75.0, 33.0, 33.0, 33.0, 33.0, 70.0, 80, true, true, defaults, Collections.emptySet()
        );
        assertEquals(2, alerts.size());
        assertEquals(VehicleAlertEvaluator.CODE_DOOR_MOVING, alerts.get(0).getCode());
        assertEquals(AlertSeverity.CRITICAL, alerts.get(0).getSeverity());
        assertEquals(VehicleAlertEvaluator.CODE_VALET_SPEED, alerts.get(1).getCode());
        assertEquals(AlertSeverity.CAUTION, alerts.get(1).getSeverity());
    }
}
