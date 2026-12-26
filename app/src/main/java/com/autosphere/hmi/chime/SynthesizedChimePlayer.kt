package com.autosphere.hmi.chime

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.autosphere.domain.profile.BrandIdentity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates brand-distinct synthesized acoustic chimes via AudioTrack.
 * Gracefully degrades on headless/silent audio backends without crashing.
 */
@Singleton
class SynthesizedChimePlayer @Inject constructor() {

    suspend fun playBrandChime(identity: BrandIdentity) = withContext(Dispatchers.IO) {
        val baseHz = identity.chimeBaseHz
        val intervals = when (identity) {
            BrandIdentity.STUDIO_GOLD -> doubleArrayOf(1.0, 1.25, 1.5)   // warm major triad
            BrandIdentity.SPORT_CRIMSON -> doubleArrayOf(1.0, 1.5, 2.0)  // crisp fifth pulse
            BrandIdentity.ELECTRIC_ICE -> doubleArrayOf(1.0, 1.189, 1.5) // ethereal crystalline
        }
        playPcm(intervals.map { baseHz * it }, durationSec = 0.55)
    }

    suspend fun playProximityBeep() = withContext(Dispatchers.IO) {
        playPcm(listOf(880.0), durationSec = 0.14)
    }

    private fun playPcm(freqs: List<Double>, durationSec: Double) {
        runCatching {
            val sampleRate = 22_050
            val totalSamples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(totalSamples)
            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val env = exp(-4.8 * t / durationSec)
                val sum = freqs.sumOf { sin(2.0 * PI * it * t) } / freqs.size
                pcm[i] = (sum * env * 0.45 * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((durationSec * 1000).toLong() + 60L)
            track.stop()
            track.release()
        }
    }
}
