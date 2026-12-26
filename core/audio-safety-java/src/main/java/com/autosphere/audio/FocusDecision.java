package com.autosphere.audio;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/** Deterministic arbitration result describing which audio source owns focus and media attenuation. */
public final class FocusDecision {
    public enum MediaAction {
        IDLE,
        FULL_VOLUME,
        DUCK_MEDIA
    }

    private final @Nullable FocusSource activeOwner;
    private final @NonNull MediaAction mediaAction;
    private final double mediaAttenuationDb;
    private final @NonNull String reason;

    public FocusDecision(
            @Nullable FocusSource activeOwner,
            @NonNull MediaAction mediaAction,
            double mediaAttenuationDb,
            @NonNull String reason
    ) {
        this.activeOwner = activeOwner;
        this.mediaAction = Objects.requireNonNull(mediaAction, "mediaAction must not be null");
        this.mediaAttenuationDb = mediaAttenuationDb;
        this.reason = Objects.requireNonNull(reason, "reason must not be null");
    }

    @Nullable
    public FocusSource getActiveOwner() {
        return activeOwner;
    }

    @NonNull
    public MediaAction getMediaAction() {
        return mediaAction;
    }

    public double getMediaAttenuationDb() {
        return mediaAttenuationDb;
    }

    @NonNull
    public String getReason() {
        return reason;
    }

    /** Linear gain multiplier in (0, 1] equivalent to {@link #getMediaAttenuationDb()}. */
    public double getMediaLinearGain() {
        if (mediaAction != MediaAction.DUCK_MEDIA) {
            return 1.0;
        }
        return Math.max(0.05, Math.min(1.0, Math.pow(10.0, mediaAttenuationDb / 20.0)));
    }
}
