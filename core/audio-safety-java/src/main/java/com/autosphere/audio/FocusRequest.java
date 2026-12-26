package com.autosphere.audio;

import org.jspecify.annotations.NonNull;

import java.util.Objects;

/** Immutable audio focus request submitted to {@link AudioFocusArbitrator}. */
public final class FocusRequest {
    private final @NonNull FocusSource source;
    private final @NonNull String reason;

    public FocusRequest(@NonNull FocusSource source, @NonNull String reason) {
        this.source = Objects.requireNonNull(source, "source must not be null");
        this.reason = Objects.requireNonNull(reason, "reason must not be null");
    }

    @NonNull
    public FocusSource getSource() {
        return source;
    }

    @NonNull
    public String getReason() {
        return reason;
    }
}
