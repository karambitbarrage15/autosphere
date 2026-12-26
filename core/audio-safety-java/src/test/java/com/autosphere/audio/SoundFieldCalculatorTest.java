package com.autosphere.audio;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SoundFieldCalculatorTest {
    private final SoundFieldCalculator calculator = new SoundFieldCalculator();

    @Test
    public void centerFocusProducesBalancedGains() {
        SpeakerGainMatrix result = calculator.calculate(0.0, 0.0, EqPreset.REFERENCE);
        assertEquals(0.0, result.getFrontLeftDb(), 0.1);
        assertEquals(0.0, result.getFrontRightDb(), 0.1);
        assertEquals(0.0, result.getRearLeftDb(), 0.1);
        assertEquals(0.0, result.getRearRightDb(), 0.1);
        assertEquals(0.0, result.getSubwooferDb(), 0.1);
        assertEquals(0.0, result.getStereoBalance(), 0.01);
        assertEquals(1.0, result.getLeftChannelLinearGain(), 0.01);
        assertEquals(1.0, result.getRightChannelLinearGain(), 0.01);
    }

    @Test
    public void frontLeftFocusAttenuatesRearRightMost() {
        SpeakerGainMatrix result = calculator.calculate(-1.0, 1.0, EqPreset.DEEP_BASS);
        assertTrue(result.getFrontLeftDb() > result.getRearRightDb());
        assertEquals(3.0, result.getFrontLeftDb(), 0.1);
        assertTrue(result.getRearRightDb() <= -7.0);
        assertTrue(result.getSubwooferDb() > 0.0);
        assertEquals(-1.0, result.getStereoBalance(), 0.01);
        assertEquals(1.0, result.getLeftChannelLinearGain(), 0.01);
        assertTrue(result.getRightChannelLinearGain() < 0.25);
    }

    @Test
    public void invalidCoordinatesClampSafely() {
        SpeakerGainMatrix nanResult = calculator.calculate(Double.NaN, Double.POSITIVE_INFINITY, EqPreset.PODCAST);
        assertEquals(0.0, nanResult.getStereoBalance(), 0.01);

        SpeakerGainMatrix extremeResult = calculator.calculate(99.0, -99.0, EqPreset.VOCAL_CLARITY);
        assertEquals(1.0, extremeResult.getStereoBalance(), 0.01);
        assertTrue(extremeResult.getRearRightDb() > extremeResult.getFrontLeftDb());
    }
}
