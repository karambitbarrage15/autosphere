package com.autosphere.audio;

import org.jspecify.annotations.NonNull;

/**
 * Immutable 5-band acoustic equalizer preset in decibels (range: [-6.0, +6.0] dB).
 * Bands correspond to 60 Hz, 230 Hz, 910 Hz, 3.6 kHz, and 14 kHz center frequencies.
 */
public enum EqPreset {
    REFERENCE("Reference", 0.0, 0.0, 0.0, 0.0, 0.0),
    VOCAL_CLARITY("Vocal Clarity", -1.0, 0.5, 2.5, 3.0, 1.0),
    CONCERT_HALL("Concert Hall", 2.5, 1.0, -0.5, 2.0, 3.5),
    DEEP_BASS("Deep Bass", 5.0, 3.0, -1.0, 0.5, 1.5),
    PODCAST("Podcast", -2.5, 1.0, 3.5, 2.0, -1.0);

    public static final double[] BAND_FREQUENCIES_HZ = {60.0, 230.0, 910.0, 3600.0, 14000.0};

    private final String displayName;
    private final double[] gainsDb;

    EqPreset(String displayName, double band0, double band1, double band2, double band3, double band4) {
        this.displayName = displayName;
        this.gainsDb = new double[]{band0, band1, band2, band3, band4};
    }

    @NonNull
    public String getDisplayName() {
        return displayName;
    }

    /** Returns a defensive copy so callers cannot mutate enum state. */
    @NonNull
    public double[] getGainsDb() {
        return gainsDb.clone();
    }

    public double getBandGainDb(int index) {
        if (index < 0 || index >= gainsDb.length) {
            throw new IndexOutOfBoundsException("EQ band index out of range: " + index);
        }
        return gainsDb[index];
    }

    /** Average mid-bass / subwoofer offset derived from the 60 Hz band. */
    public double getSubBiasDb() {
        return gainsDb[0] * 0.6;
    }
}
