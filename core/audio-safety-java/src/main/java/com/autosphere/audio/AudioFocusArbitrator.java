package com.autosphere.audio;

import org.jspecify.annotations.NonNull;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Thread-safe priority arbitrator for automotive audio focus.
 * Idempotent for repeated acquire/release calls on the same {@link FocusSource}.
 */
public final class AudioFocusArbitrator {
    private final Map<FocusSource, FocusRequest> activeRequests = new EnumMap<>(FocusSource.class);

    @NonNull
    public synchronized FocusDecision acquire(@NonNull FocusRequest request) {
        Objects.requireNonNull(request, "request must not be null");
        activeRequests.put(request.getSource(), request);
        return evaluateDecision();
    }

    @NonNull
    public synchronized FocusDecision release(@NonNull FocusSource source) {
        Objects.requireNonNull(source, "source must not be null");
        activeRequests.remove(source);
        return evaluateDecision();
    }

    @NonNull
    public synchronized FocusDecision currentDecision() {
        return evaluateDecision();
    }

    public synchronized boolean isActive(@NonNull FocusSource source) {
        return activeRequests.containsKey(Objects.requireNonNull(source));
    }

    private FocusDecision evaluateDecision() {
        if (activeRequests.isEmpty()) {
            return new FocusDecision(null, FocusDecision.MediaAction.IDLE, 0.0, "No active audio source");
        }
        FocusRequest winner = activeRequests.values().stream()
                .max(Comparator.comparingInt(req -> req.getSource().getPriority()))
                .orElseThrow();

        if (winner.getSource() == FocusSource.MEDIA_PLAYBACK) {
            return new FocusDecision(
                    FocusSource.MEDIA_PLAYBACK,
                    FocusDecision.MediaAction.FULL_VOLUME,
                    0.0,
                    winner.getReason()
            );
        }
        return new FocusDecision(
                winner.getSource(),
                FocusDecision.MediaAction.DUCK_MEDIA,
                winner.getSource().getDuckMediaDb(),
                winner.getReason()
        );
    }
}
