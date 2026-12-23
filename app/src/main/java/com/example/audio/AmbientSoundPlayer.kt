package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.model.AmbientTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val TAG = "AmbientSoundPlayer"
private const val SAMPLE_RATE = 22050

/**
 * Procedural soothing ambient sound synthesizer using Android AudioTrack.
 * Generates Gentle Rain, Forest Birds, Coffee Shop Murmur, and Lo-Fi Beats
 * offline with live volume scaling and zero external audio asset failures.
 */
class AmbientSoundPlayer(private val scope: CoroutineScope) {
    private var playbackJob: Job? = null
    private var audioTrack: AudioTrack? = null
    @Volatile
    private var currentVolume: Float = 0.55f

    fun start(track: AmbientTrack, volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
        stop()
        if (track == AmbientTrack.NONE) return

        playbackJob = scope.launch(Dispatchers.Default) {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val createdTrack = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (e: Exception) {
                Log.w(TAG, "AudioTrack unavailable in environment: ${e.message}")
                null
            } ?: return@launch

            audioTrack = createdTrack
            try {
                createdTrack.play()
                val chunk = ShortArray(2048)
                var sampleIndex = 0L
                var pink0 = 0.0
                var pink1 = 0.0
                var pink2 = 0.0
                var lowPass = 0.0
                var birdPhase = 0.0
                var birdTimer = 0
                var birdFreq = 1800.0
                val rng = Random(42)

                while (isActive) {
                    val vol = currentVolume
                    for (i in chunk.indices) {
                        val t = sampleIndex.toDouble() / SAMPLE_RATE
                        val white = rng.nextDouble() * 2.0 - 1.0
                        val rawSample = when (track) {
                            AmbientTrack.RAIN -> {
                                pink0 = 0.997 * pink0 + white * 0.03
                                pink1 = 0.985 * pink1 + white * 0.05
                                pink2 = 0.950 * pink2 + white * 0.08
                                val droplet = if (rng.nextInt(1400) == 0) 0.18 else 0.0
                                (pink0 + pink1 + pink2) * 0.42 + droplet
                            }

                            AmbientTrack.FOREST_BIRDS -> {
                                // Gentle wind rustle + periodic harmonic bird chirplets
                                lowPass = 0.975 * lowPass + white * 0.025
                                birdTimer++
                                val chirpMod = (birdTimer % 44100)
                                val chirp = if (chirpMod < 5500) {
                                    if (chirpMod == 1) birdFreq = 1550.0 + rng.nextDouble() * 850.0
                                    birdPhase += 2.0 * PI * (birdFreq + 220.0 * sin(chirpMod * 0.008)) / SAMPLE_RATE
                                    val env = sin(PI * chirpMod / 5500.0)
                                    sin(birdPhase) * env * 0.14
                                } else 0.0
                                lowPass * 0.65 + chirp
                            }

                            AmbientTrack.COFFEE_SHOP -> {
                                // Warm muffled cafe murmur + soft porcelain clink
                                lowPass = 0.992 * lowPass + white * 0.04
                                val swell = 0.7 + 0.3 * sin(2.0 * PI * 0.18 * t)
                                val clink = if (sampleIndex % 95000L < 700L) {
                                    sin(2.0 * PI * 2400.0 * t) * 0.04
                                } else 0.0
                                lowPass * swell * 0.85 + clink
                            }

                            AmbientTrack.LOFI_BEATS -> {
                                // Mellow Rhodes chord loop (Cmaj9 -> Am7 -> Fmaj7 -> G6) + warm vinyl beat
                                val barIndex = ((t / 2.0).toInt()) % 4
                                val chord = when (barIndex) {
                                    0 -> doubleArrayOf(261.63, 329.63, 392.0, 493.88)
                                    1 -> doubleArrayOf(220.00, 261.63, 329.63, 392.0)
                                    2 -> doubleArrayOf(174.61, 220.00, 261.63, 329.63)
                                    else -> doubleArrayOf(196.00, 246.94, 293.66, 329.63)
                                }
                                val beatPos = t % 0.5
                                val env = kotlin.math.exp(-beatPos * 2.2)
                                var sum = 0.0
                                for (f in chord) {
                                    sum += sin(2.0 * PI * f * t)
                                }
                                val kick = if (beatPos < 0.09) sin(2.0 * PI * (95.0 - beatPos * 450.0) * beatPos) * 0.25 else 0.0
                                val vinyl = (white * 0.012)
                                (sum / chord.size) * 0.34 * env + kick + vinyl
                            }

                            AmbientTrack.NONE -> 0.0
                        }

                        val scaled = (rawSample * vol * 32767.0).toInt().coerceIn(-32767, 32767)
                        chunk[i] = scaled.toShort()
                        sampleIndex++
                    }
                    createdTrack.write(chunk, 0, chunk.size)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Audio playback stopped: ${e.message}")
            } finally {
                runCatching {
                    createdTrack.pause()
                    createdTrack.flush()
                    createdTrack.release()
                }
            }
        }
    }

    fun setVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
    }
}
