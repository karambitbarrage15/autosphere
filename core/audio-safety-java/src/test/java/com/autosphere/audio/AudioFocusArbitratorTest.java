package com.autosphere.audio;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AudioFocusArbitratorTest {

    @Test
    public void safetyChimePreemptsLowerPrioritySources() {
        AudioFocusArbitrator arbitrator = new AudioFocusArbitrator();
        FocusDecision media = arbitrator.acquire(new FocusRequest(FocusSource.MEDIA_PLAYBACK, "Music"));
        assertEquals(FocusSource.MEDIA_PLAYBACK, media.getActiveOwner());
        assertEquals(FocusDecision.MediaAction.FULL_VOLUME, media.getMediaAction());

        FocusDecision voice = arbitrator.acquire(new FocusRequest(FocusSource.SIM_VOICE_PROMPT, "Voice"));
        assertEquals(FocusSource.SIM_VOICE_PROMPT, voice.getActiveOwner());
        assertEquals(-12.0, voice.getMediaAttenuationDb(), 0.01);

        FocusDecision reverse = arbitrator.acquire(new FocusRequest(FocusSource.REVERSE_PARK_SENSOR, "Reverse"));
        assertEquals(FocusSource.REVERSE_PARK_SENSOR, reverse.getActiveOwner());

        FocusDecision safety = arbitrator.acquire(new FocusRequest(FocusSource.SAFETY_CHIME, "Low tire"));
        assertEquals(FocusSource.SAFETY_CHIME, safety.getActiveOwner());
        assertEquals(-14.0, safety.getMediaAttenuationDb(), 0.01);
        assertTrue(safety.getMediaLinearGain() < 0.25);
    }

    @Test
    public void releasingHigherPriorityRestoresPreviousOwner() {
        AudioFocusArbitrator arbitrator = new AudioFocusArbitrator();
        arbitrator.acquire(new FocusRequest(FocusSource.MEDIA_PLAYBACK, "Music"));
        arbitrator.acquire(new FocusRequest(FocusSource.SIM_VOICE_PROMPT, "Voice"));
        arbitrator.acquire(new FocusRequest(FocusSource.SAFETY_CHIME, "Door open"));

        FocusDecision afterSafety = arbitrator.release(FocusSource.SAFETY_CHIME);
        assertEquals(FocusSource.SIM_VOICE_PROMPT, afterSafety.getActiveOwner());

        FocusDecision afterVoice = arbitrator.release(FocusSource.SIM_VOICE_PROMPT);
        assertEquals(FocusSource.MEDIA_PLAYBACK, afterVoice.getActiveOwner());
        assertEquals(FocusDecision.MediaAction.FULL_VOLUME, afterVoice.getMediaAction());

        FocusDecision afterAll = arbitrator.release(FocusSource.MEDIA_PLAYBACK);
        assertNull(afterAll.getActiveOwner());
        assertEquals(FocusDecision.MediaAction.IDLE, afterAll.getMediaAction());
    }

    @Test
    public void duplicateAcquireAndReleaseAreIdempotent() {
        AudioFocusArbitrator arbitrator = new AudioFocusArbitrator();
        arbitrator.acquire(new FocusRequest(FocusSource.MEDIA_PLAYBACK, "Music"));
        arbitrator.acquire(new FocusRequest(FocusSource.MEDIA_PLAYBACK, "Music"));
        FocusDecision decision = arbitrator.release(FocusSource.SAFETY_CHIME);
        assertEquals(FocusSource.MEDIA_PLAYBACK, decision.getActiveOwner());
    }
}
