package com.autosphere.persistence.export

import com.autosphere.domain.vehicle.LoggedVehicleAlert
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvAlertExporterTest {
    private val exporter = CsvAlertExporter()

    @Test
    fun emitsHeaderAndEscapesCommasAndQuotes() {
        val alerts = listOf(
            LoggedVehicleAlert(
                id = 7L,
                code = "TPMS_FL_LOW",
                severityName = "CAUTION",
                messageKey = "alert, \"fl\"",
                measuredValue = 25.4,
                thresholdValue = 28.0,
                triggeredAtEpochMs = 1_700_000_000_000L,
                acknowledged = false,
            ),
        )
        val csv = exporter.buildCsvContent(alerts)
        assertTrue(csv.startsWith("id,code,severity,message_key,measured_value,threshold_value,triggered_at_iso,acknowledged"))
        assertTrue(csv.contains("\"alert, \"\"fl\"\"\""))
        assertTrue(csv.contains("TPMS_FL_LOW"))
        assertTrue(csv.contains("25.4"))
    }
}
