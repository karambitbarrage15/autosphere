package com.autosphere.hmi.media

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.autosphere.audio.AudioFocusArbitrator
import com.autosphere.audio.FocusDecision
import com.autosphere.audio.FocusRequest
import com.autosphere.audio.FocusSource
import com.autosphere.audio.SoundFieldCalculator
import com.autosphere.audio.SpeakerGainMatrix
import com.autosphere.audio.SpeedVolumeCompensator
import com.autosphere.domain.media.PlaybackSnapshot
import com.autosphere.domain.media.Track
import com.autosphere.domain.profile.BrandIdentity
import com.autosphere.domain.repositories.MediaRepository
import com.autosphere.domain.repositories.ProfileRepository
import com.autosphere.domain.repositories.VehicleRepository
import com.autosphere.hmi.chime.SynthesizedChimePlayer
import com.autosphere.hmi.di.AppScope
import com.autosphere.hmi.service.AutoSphereMediaService
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.pow

/**
 * Single reactive coordinator bridging Media3 MediaController, Java AudioFocusArbitrator,
 * Java SpeedVolumeCompensator (SDVC), Java SoundFieldCalculator, and brand chime synthesis.
 */
@Singleton
class PlaybackCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val mediaRepository: MediaRepository,
    private val profileRepository: ProfileRepository,
    private val vehicleRepository: VehicleRepository,
    private val soundFieldCalculator: SoundFieldCalculator,
    private val sdvcCompensator: SpeedVolumeCompensator,
    private val focusArbitrator: AudioFocusArbitrator,
    private val chimePlayer: SynthesizedChimePlayer,
    @AppScope private val scope: CoroutineScope,
) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var cachedTracks: List<Track> = emptyList()
    private var userVolume: Float = 0.72f

    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    private val _speakerMatrix = MutableStateFlow(
        soundFieldCalculator.calculate(0.0, 0.2, profileRepository.activeProfile.value.eqPreset),
    )
    val speakerMatrix: StateFlow<SpeakerGainMatrix> = _speakerMatrix.asStateFlow()

    init {
        connectController()
        observeTracksAndDsp()
        startPositionTicker()
    }

    private fun connectController() {
        val token = SessionToken(context, ComponentName(context, AutoSphereMediaService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { mc ->
                    controller = mc
                    mc.addListener(playerListener)
                    syncFromPlayer()
                    applyEffectiveVolume()
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun observeTracksAndDsp() {
        scope.launch {
            mediaRepository.observeTracks().collect { tracks ->
                cachedTracks = tracks
                if (_snapshot.value.currentTrack == null && tracks.isNotEmpty()) {
                    _snapshot.value = _snapshot.value.copy(currentTrack = tracks.first(), durationMs = tracks.first().durationMs)
                }
            }
        }
        scope.launch {
            combine(
                profileRepository.activeProfile,
                vehicleRepository.vehicleStatus,
                mediaRepository.routeState,
            ) { profile, vehicle, route ->
                val matrix = soundFieldCalculator.calculate(profile.focusX, profile.focusY, profile.eqPreset)
                val boostDb = sdvcCompensator.computeGainBoostDb(vehicle.speedKmh, profile.sdvcSensitivity)
                val noiseDba = sdvcCompensator.estimateCabinNoiseDba(vehicle.speedKmh)
                Triple(matrix, boostDb to noiseDba, route)
            }.collect { (matrix, sdvc, route) ->
                _speakerMatrix.value = matrix
                _snapshot.value = _snapshot.value.copy(
                    sdvcBoostDb = sdvc.first,
                    estimatedNoiseDba = sdvc.second,
                    routeState = route,
                )
                applyEffectiveVolume()
            }
        }
    }

    private fun startPositionTicker() {
        scope.launch(Dispatchers.Main.immediate) {
            while (isActive) {
                delay(500L)
                if (controller?.isPlaying == true) {
                    syncFromPlayer()
                }
            }
        }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
            focusArbitrator.release(FocusSource.MEDIA_PLAYBACK)
        } else {
            focusArbitrator.acquire(FocusRequest(FocusSource.MEDIA_PLAYBACK, "Media playback"))
            mc.play()
        }
        syncFromPlayer()
        applyEffectiveVolume()
    }

    fun nextTrack() {
        val mc = controller ?: return
        mc.seekToNextMediaItem()
        syncFromPlayer()
    }

    fun previousTrack() {
        val mc = controller ?: return
        mc.seekToPreviousMediaItem()
        syncFromPlayer()
    }

    fun selectTrack(index: Int) {
        val mc = controller ?: return
        if (index in 0 until mc.mediaItemCount) {
            mc.seekTo(index, 0L)
            focusArbitrator.acquire(FocusRequest(FocusSource.MEDIA_PLAYBACK, "Track selected"))
            mc.play()
            syncFromPlayer()
            applyEffectiveVolume()
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
        syncFromPlayer()
    }

    fun setUserVolume(volume: Float) {
        userVolume = volume.coerceIn(0f, 1f)
        _snapshot.value = _snapshot.value.copy(userVolume = userVolume)
        applyEffectiveVolume()
    }

    fun triggerBrandChime(identity: BrandIdentity, reason: String) {
        scope.launch {
            applyFocusDecision(focusArbitrator.acquire(FocusRequest(FocusSource.SAFETY_CHIME, reason)))
            chimePlayer.playBrandChime(identity)
            delay(400L)
            applyFocusDecision(focusArbitrator.release(FocusSource.SAFETY_CHIME))
        }
    }

    fun setReverseSensorFocus(active: Boolean) {
        val decision = if (active) {
            focusArbitrator.acquire(FocusRequest(FocusSource.REVERSE_PARK_SENSOR, "Reverse park assist"))
        } else {
            focusArbitrator.release(FocusSource.REVERSE_PARK_SENSOR)
        }
        applyFocusDecision(decision)
    }

    suspend fun runWithVoiceFocus(reason: String, block: suspend () -> Unit) {
        applyFocusDecision(focusArbitrator.acquire(FocusRequest(FocusSource.SIM_VOICE_PROMPT, reason)))
        try {
            block()
        } finally {
            applyFocusDecision(focusArbitrator.release(FocusSource.SIM_VOICE_PROMPT))
        }
    }

    private fun applyFocusDecision(decision: FocusDecision) {
        _snapshot.value = _snapshot.value.copy(
            activeFocusOwner = decision.activeOwner?.name ?: "IDLE",
            duckingAttenuationDb = if (decision.mediaAction == FocusDecision.MediaAction.DUCK_MEDIA) {
                decision.mediaAttenuationDb
            } else {
                0.0
            },
        )
        applyEffectiveVolume()
    }

    private fun applyEffectiveVolume() {
        val mc = controller ?: return
        val decision = focusArbitrator.currentDecision()
        val sdvcFactor = 10.0.pow(_snapshot.value.sdvcBoostDb / 20.0).toFloat()
        val duckFactor = decision.mediaLinearGain.toFloat()
        val target = (userVolume * sdvcFactor * duckFactor).coerceIn(0.05f, 1f)
        scope.launch(Dispatchers.Main.immediate) {
            mc.volume = target
        }
    }

    private fun syncFromPlayer() {
        val mc = controller ?: return
        val activeId = mc.currentMediaItem?.mediaId
        val matched = cachedTracks.firstOrNull { it.id == activeId } ?: cachedTracks.getOrNull(mc.currentMediaItemIndex)
        val decision = focusArbitrator.currentDecision()
        _snapshot.value = _snapshot.value.copy(
            currentTrack = matched ?: _snapshot.value.currentTrack,
            isPlaying = mc.isPlaying,
            positionMs = mc.currentPosition.coerceAtLeast(0L),
            durationMs = mc.duration.takeIf { it > 0L } ?: matched?.durationMs ?: 0L,
            activeFocusOwner = decision.activeOwner?.name ?: "IDLE",
            duckingAttenuationDb = if (decision.mediaAction == FocusDecision.MediaAction.DUCK_MEDIA) {
                decision.mediaAttenuationDb
            } else {
                0.0
            },
        )
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) = syncFromPlayer()
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = syncFromPlayer()
    }
}
