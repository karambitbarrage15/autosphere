package com.autosphere.audio;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SpeedVolumeCompensatorTest {
    private final SpeedVolumeCompensator compensator = new SpeedVolumeCompensator();

    @Test
    public void stationaryOrZeroSensitivityGivesZeroBoost() {
        assertEquals(0.0, compensator.computeGainBoostDb(0.0, 1.0), 0.01);
        assertEquals(0.0, compensator.computeGainBoostDb(100.0, 0.0), 0.01);
        assertEquals(0.0, compensator.computeGainBoostDb(-25.0, 0.8), 0.01);
        assertEquals(0.0, compensator.computeGainBoostDb(Double.NaN, 0.8), 0.01);
    }

    @Test
    public void gainIncreasesMonotonicallyAndCapsAtNineDb() {
        double city = compensator.computeGainBoostDb(40.0, 0.8);
        double highway = compensator.computeGainBoostDb(110.0, 0.8);
        double max = compensator.computeGainBoostDb(220.0, 1.0);
        assertTrue(city > 0.0);
        assertTrue(highway > city);
        assertEquals(9.0, max, 0.01);
    }

    @Test
    public void cabinNoiseFloorRisesWithSpeed() {
        double parkedNoise = compensator.estimateCabinNoiseDba(0.0);
        double highwayNoise = compensator.estimateCabinNoiseDba(120.0);
        assertEquals(46.0, parkedNoise, 0.01);
        assertTrue(highwayNoise > parkedNoise + 20.0);
    }
}
