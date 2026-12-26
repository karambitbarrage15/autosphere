package com.autosphere.domain.media

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val rawResName: String,
    val artworkResName: String,
    val genre: String,
    val sortOrder: Int,
)

data class AudioRouteState(
    val bluetoothConnected: Boolean = true,
    val deviceName: String = "Pixel 9 Pro (BT Audio)",
    val codecLabel: String = "LDAC Sim",
)

data class PlaybackSnapshot(
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val userVolume: Float = 0.72f,
    val sdvcBoostDb: Double = 0.0,
    val estimatedNoiseDba: Double = 46.0,
    val activeFocusOwner: String = "MEDIA_PLAYBACK",
    val duckingAttenuationDb: Double = 0.0,
    val routeState: AudioRouteState = AudioRouteState(),
    val errorMessage: String? = null,
)
