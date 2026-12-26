package com.autosphere.hmi.service

import android.content.ContentResolver
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.autosphere.domain.media.Track
import com.autosphere.domain.repositories.MediaRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Persistent background playback service backed by AndroidX Media3 ExoPlayer & MediaSessionService.
 * Loads offline bundled raw audio stems from Room seed records.
 */
@AndroidEntryPoint
class AutoSphereMediaService : MediaSessionService() {

    @Inject lateinit var mediaRepository: MediaRepository

    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate() {
        super.onCreate()
        val attributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(attributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ALL
            }
        exoPlayer = player
        mediaSession = MediaSession.Builder(this, player).build()

        serviceScope.launch {
            val tracks = mediaRepository.observeTracks().first()
            if (tracks.isNotEmpty() && player.mediaItemCount == 0) {
                player.setMediaItems(tracks.map { it.toMediaItem() })
                player.prepare()
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        exoPlayer = null
        super.onDestroy()
    }

    private fun Track.toMediaItem(): MediaItem {
        val rawId = resources.getIdentifier(rawResName, "raw", packageName)
        val uri = if (rawId != 0) {
            Uri.Builder()
                .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
                .authority(packageName)
                .appendPath(rawId.toString())
                .build()
        } else {
            Uri.EMPTY
        }
        return MediaItem.Builder()
            .setMediaId(id)
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .build(),
            )
            .build()
    }
}
