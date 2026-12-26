package com.autosphere.persistence.export

import com.autosphere.domain.vehicle.LoggedVehicleAlert
import java.io.File
import java.time.Instant

/** Exports logged simulated vehicle alerts as RFC-4180 escaped CSV for Android FileProvider sharing. */
class CsvAlertExporter {
    fun buildCsvContent(alerts: List<LoggedVehicleAlert>): String {
        val builder = StringBuilder()
        builder.appendLine("id,code,severity,message_key,measured_value,threshold_value,triggered_at_iso,acknowledged")
        alerts.forEach { alert ->
            builder.append(alert.id).append(',')
                .append(escapeCsv(alert.code)).append(',')
                .append(escapeCsv(alert.severityName)).append(',')
                .append(escapeCsv(alert.messageKey)).append(',')
                .append(alert.measuredValue).append(',')
                .append(alert.thresholdValue).append(',')
                .append(escapeCsv(Instant.ofEpochMilli(alert.triggeredAtEpochMs).toString())).append(',')
                .append(alert.acknowledged)
                .appendLine()
        }
        return builder.toString()
    }

    fun writeToDirectory(directory: File, fileName: String, alerts: List<LoggedVehicleAlert>): Result<File> =
        runCatching {
            if (!directory.exists()) {
                directory.mkdirs()
            }
            val output = File(directory, fileName)
            output.writeText(buildCsvContent(alerts), Charsets.UTF_8)
            output
        }

    private fun escapeCsv(raw: String): String {
        if (!raw.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            return raw
        }
        return "\"${raw.replace("\"", "\"\"")}\""
    }
}
