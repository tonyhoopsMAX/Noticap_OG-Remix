package com.noticap_re.nipkilabs.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.noticap_re.nipkilabs.data.SoundPack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class UiSound {
    TAP,
    TOGGLE_ON,
    TOGGLE_OFF,
    SUCCESS,
}

enum class SoundCue {
    SERVICE_STARTED,
    NOTIF_HELD,
    DAILY_MAX_MILESTONE,
    LEADERBOARD_RANK_UP,
}

enum class HolidayChime {
    TAB_SOFT,
    GAME_COIN,
    COSMETIC_EQUIP,
    GAME_WIN,
    FOCUS_JINGLE,
    INTRO_MELODY,
}

/**
 * Zero-asset AudioTrack sound synthesizer for NotiCap OG.
 * Houses NotiCapSoundPlayer, NotificationSoundBucket (4 packs), and HolidaySoundEngine.
 */
object NotiCapSoundPlayer {
    internal const val SAMPLE_RATE = 24_000
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "noticap-sfx").apply { isDaemon = true }
    }

    @Volatile
    var enabled: Boolean = true

    @Volatile
    var soundPack: SoundPack = SoundPack.CLASSIC_BELL

    fun play(sound: UiSound) {
        if (!enabled) return
        val pack = soundPack
        submitPcm {
            when (sound) {
                UiSound.TAP -> when (pack) {
                    SoundPack.CALM_ZEN -> synthTone(432.0, 528.0, 40, 0.12)
                    SoundPack.RETRO_ARCADE -> synthSquareTone(660.0, 880.0, 28, 0.10)
                    SoundPack.HOLIDAY_BOX -> synthTone(784.0, 987.77, 38, 0.14)
                    SoundPack.CLASSIC_BELL -> synthTone(580.0, 740.0, 36, 0.15)
                }
                UiSound.TOGGLE_ON -> synthChord(doubleArrayOf(523.25, 783.99), durationMs = 95, staggerMs = 28, gain = 0.17)
                UiSound.TOGGLE_OFF -> synthChord(doubleArrayOf(659.25, 440.0), durationMs = 90, staggerMs = 25, gain = 0.14)
                UiSound.SUCCESS -> synthChord(doubleArrayOf(523.25, 659.25, 1046.5), durationMs = 155, staggerMs = 36, gain = 0.18)
            }
        }
    }

    internal fun submitPcm(generator: () -> ShortArray) {
        executor.execute {
            runCatching {
                val pcm = generator()
                if (pcm.isEmpty()) return@execute
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                try {
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    Thread.sleep((pcm.size * 1000L / SAMPLE_RATE) + 30L)
                } finally {
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }
        }
    }

    internal fun synthTone(
        freqStart: Double,
        freqEnd: Double,
        durationMs: Int,
        gain: Double,
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (i / (SAMPLE_RATE * 0.004)).coerceAtMost(1.0)
            val decay = exp(-t * 5.2)
            val sample = sin(phase) * attack * decay * gain
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    internal fun synthSquareTone(
        freqStart: Double,
        freqEnd: Double,
        durationMs: Int,
        gain: Double,
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val raw = if (sin(phase) >= 0.0) 1.0 else -1.0
            val decay = exp(-t * 4.5)
            val sample = raw * decay * gain
            out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    internal fun synthChord(
        freqs: DoubleArray,
        durationMs: Int,
        staggerMs: Int,
        gain: Double,
    ): ShortArray {
        val totalMs = durationMs + (freqs.size - 1) * staggerMs
        val count = (SAMPLE_RATE * totalMs) / 1000
        val mix = DoubleArray(count)
        val noteLen = (SAMPLE_RATE * durationMs) / 1000
        val perNoteGain = gain / freqs.size.coerceAtLeast(1)
        freqs.forEachIndexed { idx, freq ->
            val start = (SAMPLE_RATE * idx * staggerMs) / 1000
            for (j in 0 until noteLen) {
                val outIdx = start + j
                if (outIdx >= count) break
                val t = j.toDouble() / noteLen
                val attack = (j / (SAMPLE_RATE * 0.006)).coerceAtMost(1.0)
                val decay = exp(-t * 4.0)
                val env = attack * decay * perNoteGain
                mix[outIdx] += (sin(2.0 * PI * freq * j / SAMPLE_RATE) + 0.18 * sin(4.0 * PI * freq * j / SAMPLE_RATE)) * env
            }
        }
        return ShortArray(count) { i ->
            (mix[i] * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}

object NotificationSoundBucket {
    fun playCue(cue: SoundCue) {
        if (!NotiCapSoundPlayer.enabled) return
        val pack = NotiCapSoundPlayer.soundPack
        NotiCapSoundPlayer.submitPcm {
            when (cue) {
                SoundCue.SERVICE_STARTED -> when (pack) {
                    SoundPack.CALM_ZEN -> NotiCapSoundPlayer.synthChord(doubleArrayOf(396.0, 528.0, 639.0), 190, 55, 0.16)
                    SoundPack.RETRO_ARCADE -> NotiCapSoundPlayer.synthSquareTone(440.0, 880.0, 120, 0.10)
                    SoundPack.HOLIDAY_BOX -> NotiCapSoundPlayer.synthChord(doubleArrayOf(659.25, 783.99, 1046.5), 180, 48, 0.16)
                    SoundPack.CLASSIC_BELL -> NotiCapSoundPlayer.synthChord(doubleArrayOf(523.25, 659.25, 783.99), 180, 45, 0.16)
                }
                SoundCue.NOTIF_HELD -> when (pack) {
                    SoundPack.CALM_ZEN -> NotiCapSoundPlayer.synthTone(432.0, 396.0, 65, 0.10)
                    SoundPack.RETRO_ARCADE -> NotiCapSoundPlayer.synthSquareTone(520.0, 330.0, 50, 0.08)
                    SoundPack.HOLIDAY_BOX -> NotiCapSoundPlayer.synthTone(987.77, 783.99, 70, 0.11)
                    SoundPack.CLASSIC_BELL -> NotiCapSoundPlayer.synthTone(659.25, 523.25, 60, 0.11)
                }
                SoundCue.DAILY_MAX_MILESTONE -> NotiCapSoundPlayer.synthChord(
                    doubleArrayOf(523.25, 659.25, 783.99, 1046.5),
                    durationMs = 220,
                    staggerMs = 55,
                    gain = 0.18,
                )
                SoundCue.LEADERBOARD_RANK_UP -> NotiCapSoundPlayer.synthChord(
                    doubleArrayOf(587.33, 739.99, 880.0, 1174.66),
                    durationMs = 210,
                    staggerMs = 50,
                    gain = 0.18,
                )
            }
        }
    }
}

object HolidaySoundEngine {
    fun play(chime: HolidayChime) {
        if (!NotiCapSoundPlayer.enabled) return
        NotiCapSoundPlayer.submitPcm {
            when (chime) {
                HolidayChime.TAB_SOFT -> NotiCapSoundPlayer.synthTone(698.46, 783.99, 34, 0.12)
                HolidayChime.GAME_COIN -> NotiCapSoundPlayer.synthChord(
                    doubleArrayOf(987.77, 1318.51),
                    durationMs = 110,
                    staggerMs = 45,
                    gain = 0.17,
                )
                HolidayChime.COSMETIC_EQUIP -> NotiCapSoundPlayer.synthChord(
                    doubleArrayOf(659.25, 880.0, 1174.66),
                    durationMs = 160,
                    staggerMs = 42,
                    gain = 0.18,
                )
                HolidayChime.GAME_WIN -> NotiCapSoundPlayer.synthChord(
                    doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.51),
                    durationMs = 220,
                    staggerMs = 52,
                    gain = 0.20,
                )
                HolidayChime.FOCUS_JINGLE -> NotiCapSoundPlayer.synthChord(
                    doubleArrayOf(587.33, 783.99, 987.77),
                    durationMs = 200,
                    staggerMs = 60,
                    gain = 0.16,
                )
                HolidayChime.INTRO_MELODY -> NotiCapSoundPlayer.synthChord(
                    doubleArrayOf(659.25, 783.99, 987.77, 1174.66, 1318.51),
                    durationMs = 250,
                    staggerMs = 85,
                    gain = 0.16,
                )
            }
        }
    }
}
