package com.autosphere.domain.profile

import com.autosphere.domain.vehicle.DriveGear

data class DistractionRestrictionState(
    val isDrivingLocked: Boolean,
    val isValetLocked: Boolean,
    val showReverseOverlay: Boolean,
    val reasonKey: String?,
) {
    val playlistScrollLocked: Boolean get() = isDrivingLocked
    val eqEditingLocked: Boolean get() = isDrivingLocked || isValetLocked
    val brandThemeLocked: Boolean get() = isDrivingLocked || isValetLocked
    val settingsEditingLocked: Boolean get() = isDrivingLocked || isValetLocked
    val doorToggleLocked: Boolean get() = isDrivingLocked
}

/**
 * Pure domain policy deciding which complex HMI controls must lock while moving,
 * reversing, or in Valet mode.
 */
object DriverDistractionPolicy {
    fun evaluate(
        speedKmh: Double,
        gear: DriveGear,
        profileId: DriverProfileId,
        lockoutToggleEnabled: Boolean = true,
    ): DistractionRestrictionState {
        val reverseActive = gear == DriveGear.REVERSE
        val moving = lockoutToggleEnabled && speedKmh > 0.5 && gear != DriveGear.PARK
        val valet = profileId.isValet

        val reason = when {
            reverseActive -> "lockout_reason_reverse"
            moving -> "lockout_reason_driving"
            valet -> "lockout_reason_valet"
            else -> null
        }
        return DistractionRestrictionState(
            isDrivingLocked = moving,
            isValetLocked = valet,
            showReverseOverlay = reverseActive,
            reasonKey = reason,
        )
    }
}
