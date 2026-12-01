package com.interactimuse.spatial.content.leonardo

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val NativeSampleRate = 48000

/**
 * Direct 48kHz Stereo PCM AudioTrack engine routed through USAGE_MEDIA / STREAM_MUSIC
 * so PICO Emulator & PICO OS Spatializer play every chime clearly with zero flag mismatch.
 */
internal class MuseumAudioEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val activeTracks = mutableSetOf<AudioTrack>()

    // Pre-synthesized 48kHz stereo buffers (ready immediately in memory)
    private val harpNotes: List<ShortArray> by lazy {
        val freqs = doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1174.66)
        val pans = doubleArrayOf(-0.30, -0.15, 0.0, 0.15, 0.30)
        freqs.mapIndexed { idx, hz ->
            synthesizeStereoChime(
                freqs = doubleArrayOf(hz),
                durationSec = 1.15,
                decay = 3.2,
                masterGain = 0.88,
                pan = pans[idx],
            )
        }
    }

    private val tapBuffer: ShortArray by lazy {
        synthesizeStereoChime(
            freqs = doubleArrayOf(659.25, 1318.51),
            durationSec = 0.36,
            decay = 10.5,
            masterGain = 0.86,
        )
    }

    private val tabBuffers: List<ShortArray> by lazy {
        listOf(587.33, 659.25, 783.99).map { hz ->
            synthesizeStereoChime(
                freqs = doubleArrayOf(hz, hz * 1.5),
                durationSec = 0.45,
                decay = 7.5,
                masterGain = 0.88,
            )
        }
    }

    private val focusBuffer: ShortArray by lazy {
        synthesizeStereoGlide(523.25, 880.0, durationSec = 0.62, masterGain = 0.90)
    }

    private val compareEnterBuffer: ShortArray by lazy {
        synthesizeStereoChime(
            freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.50),
            durationSec = 1.05,
            decay = 3.6,
            masterGain = 0.92,
        )
    }

    private val compareExitBuffer: ShortArray by lazy {
        synthesizeStereoChime(
            freqs = doubleArrayOf(440.0, 523.25, 659.25),
            durationSec = 0.85,
            decay = 4.2,
            masterGain = 0.86,
        )
    }

    @Volatile
    var muted: Boolean = false

    fun playEntranceArpeggio() {
        if (muted) return
        scope.launch {
            harpNotes.forEach { pcm ->
                if (!muted) {
                    playStaticBuffer(pcm)
                }
                delay(230L)
            }
        }
    }

    fun playTap() {
        if (!muted) scope.launch { playStaticBuffer(tapBuffer) }
    }

    fun playTabSwitch(index: Int) {
        if (!muted) {
            scope.launch {
                playStaticBuffer(tabBuffers.getOrElse(index) { tapBuffer })
            }
        }
    }

    fun playHotspotFocus() {
        if (!muted) scope.launch { playStaticBuffer(focusBuffer) }
    }

    fun playCompareToggle(entering: Boolean) {
        if (!muted) {
            scope.launch {
                playStaticBuffer(if (entering) compareEnterBuffer else compareExitBuffer)
            }
        }
    }

    private fun playStaticBuffer(stereoPcm: ShortArray) {
        val byteCount = stereoPcm.size * 2
        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(NativeSampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteCount)
                .build()
        } catch (_: Exception) {
            return
        }

        synchronized(activeTracks) { activeTracks.add(track) }
        track.write(stereoPcm, 0, stereoPcm.size)
        track.setVolume(0.95f)
        track.play()

        val durationMs = (stereoPcm.size / 2 * 1000L / NativeSampleRate) + 120L
        scope.launch {
            delay(durationMs)
            synchronized(activeTracks) { activeTracks.remove(track) }
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    fun release() {
        scope.cancel()
        synchronized(activeTracks) {
            activeTracks.forEach { t ->
                runCatching {
                    t.stop()
                    t.release()
                }
            }
            activeTracks.clear()
        }
    }
}

@Composable
internal fun rememberMuseumAudioEngine(): MuseumAudioEngine {
    val engine = remember { MuseumAudioEngine() }
    DisposableEffect(engine) {
        onDispose { engine.release() }
    }
    return engine
}

private fun synthesizeStereoChime(
    freqs: DoubleArray,
    durationSec: Double,
    decay: Double,
    masterGain: Double,
    pan: Double = 0.0,
): ShortArray {
    val frames = (NativeSampleRate * durationSec).toInt()
    val stereo = ShortArray(frames * 2)
    val norm = masterGain / freqs.size.coerceAtLeast(1)
    val leftGain = (1.0 - pan.coerceAtLeast(0.0)).coerceIn(0.25, 1.0)
    val rightGain = (1.0 + pan.coerceAtMost(0.0)).coerceIn(0.25, 1.0)

    for (i in 0 until frames) {
        val t = i.toDouble() / NativeSampleRate
        val attack = (t / 0.010).coerceAtMost(1.0)
        val env = attack * exp(-decay * t)
        var wave = 0.0
        for (f in freqs) {
            wave += sin(2.0 * PI * f * t) * 0.72 +
                sin(2.0 * PI * (f * 2.0) * t) * 0.20 * exp(-decay * 1.4 * t) +
                sin(2.0 * PI * (f * 3.0) * t) * 0.08 * exp(-decay * 2.0 * t)
        }
        val amp = wave * env * norm * Short.MAX_VALUE
        stereo[i * 2] = (amp * leftGain).toInt().coerceIn(-32767, 32767).toShort()
        stereo[i * 2 + 1] = (amp * rightGain).toInt().coerceIn(-32767, 32767).toShort()
    }
    return stereo
}

private fun synthesizeStereoGlide(
    startHz: Double,
    endHz: Double,
    durationSec: Double,
    masterGain: Double,
): ShortArray {
    val frames = (NativeSampleRate * durationSec).toInt()
    val stereo = ShortArray(frames * 2)
    var phase = 0.0
    for (i in 0 until frames) {
        val t = i.toDouble() / NativeSampleRate
        val p = (t / durationSec).coerceIn(0.0, 1.0)
        val hz = startHz + (endHz - startHz) * (1.0 - (1.0 - p) * (1.0 - p))
        phase += 2.0 * PI * hz / NativeSampleRate
        val attack = (t / 0.012).coerceAtMost(1.0)
        val env = attack * exp(-4.5 * t)
        val wave = sin(phase) * 0.72 + sin(2.0 * PI * endHz * t) * 0.28 * p
        val s = (wave * env * masterGain * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        stereo[i * 2] = s
        stereo[i * 2 + 1] = s
    }
    return stereo
}
