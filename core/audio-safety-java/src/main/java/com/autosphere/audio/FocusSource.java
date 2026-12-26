package com.autosphere.audio;

/**
 * Automotive audio focus sources ordered strictly by priority.
 * Safety chimes always preempt reverse sensors, voice prompts, and media playback.
 */
public enum FocusSource {
    MEDIA_PLAYBACK(10, 0.0),
    SIM_VOICE_PROMPT(50, -12.0),
    REVERSE_PARK_SENSOR(75, -9.0),
    SAFETY_CHIME(100, -14.0);

    private final int priority;
    private final double duckMediaDb;

    FocusSource(int priority, double duckMediaDb) {
        this.priority = priority;
        this.duckMediaDb = duckMediaDb;
    }

    public int getPriority() {
        return priority;
    }

    /** Attenuation applied to MEDIA_PLAYBACK while this higher-priority source holds focus. */
    public double getDuckMediaDb() {
        return duckMediaDb;
    }
}
