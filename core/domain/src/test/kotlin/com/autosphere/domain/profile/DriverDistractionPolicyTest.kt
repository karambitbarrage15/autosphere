package com.autosphere.domain.profile

import com.autosphere.domain.vehicle.DriveGear
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DriverDistractionPolicyTest {

    @Test
    fun parkedDriverHasFullUnrestrictedAccess() {
        val state = DriverDistractionPolicy.evaluate(0.0, DriveGear.PARK, DriverProfileId.DRIVER_A)
        assertFalse(state.isDrivingLocked)
        assertFalse(state.isValetLocked)
        assertFalse(state.showReverseOverlay)
        assertFalse(state.eqEditingLocked)
        assertNull(state.reasonKey)
    }

    @Test
    fun movingVehicleLocksComplexControls() {
        val state = DriverDistractionPolicy.evaluate(42.0, DriveGear.DRIVE, DriverProfileId.DRIVER_A)
        assertTrue(state.isDrivingLocked)
        assertTrue(state.playlistScrollLocked)
        assertTrue(state.eqEditingLocked)
        assertTrue(state.brandThemeLocked)
        assertEquals("lockout_reason_driving", state.reasonKey)
    }

    @Test
    fun valetLocksBrandAndEqEvenWhenParked() {
        val state = DriverDistractionPolicy.evaluate(0.0, DriveGear.PARK, DriverProfileId.VALET)
        assertFalse(state.isDrivingLocked)
        assertTrue(state.isValetLocked)
        assertTrue(state.eqEditingLocked)
        assertTrue(state.brandThemeLocked)
        assertEquals("lockout_reason_valet", state.reasonKey)
    }

    @Test
    fun reverseGearEnablesOverlay() {
        val state = DriverDistractionPolicy.evaluate(5.0, DriveGear.REVERSE, DriverProfileId.DRIVER_B)
        assertTrue(state.showReverseOverlay)
        assertEquals("lockout_reason_reverse", state.reasonKey)
    }
}
