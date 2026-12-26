package com.autosphere.hmi.media

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.autosphere.domain.media.PlaybackSnapshot
import com.autosphere.domain.media.Track
import com.autosphere.domain.profile.DriverDistractionPolicy
import com.autosphere.domain.repositories.MediaRepository
import com.autosphere.domain.repositories.ProfileRepository
import com.autosphere.domain.repositories.VehicleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class MediaUiState(
    val snapshot: PlaybackSnapshot = PlaybackSnapshot(),
    val tracks: List<Track> = emptyList(),
    val playlistScrollLocked: Boolean = false,
)

@HiltViewModel
class MediaViewModel @Inject constructor(
    mediaRepository: MediaRepository,
    vehicleRepository: VehicleRepository,
    profileRepository: ProfileRepository,
    private val playbackCoordinator: PlaybackCoordinator,
) : ViewModel() {

    val uiState: StateFlow<MediaUiState> = combine(
        playbackCoordinator.snapshot,
        mediaRepository.observeTracks(),
        vehicleRepository.vehicleStatus,
        profileRepository.activeProfile,
        profileRepository.driveLockoutEnabled,
    ) { snapshot, tracks, vehicle, profile, lockoutEnabled ->
        val restriction = DriverDistractionPolicy.evaluate(vehicle.speedKmh, vehicle.gear, profile.id, lockoutEnabled)
        MediaUiState(snapshot, tracks, restriction.playlistScrollLocked)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), MediaUiState())

    fun togglePlayPause() = playbackCoordinator.togglePlayPause()
    fun nextTrack() = playbackCoordinator.nextTrack()
    fun previousTrack() = playbackCoordinator.previousTrack()
    fun selectTrack(index: Int) = playbackCoordinator.selectTrack(index)
    fun seekTo(positionMs: Long) = playbackCoordinator.seekTo(positionMs)
    fun setVolume(volume: Float) = playbackCoordinator.setUserVolume(volume)
}
