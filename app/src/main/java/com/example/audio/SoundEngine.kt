package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundEffect {
    JUMP,
    TRAMPOLINE,
    STAR_SHARD,
    BIG_STAR,
    CHECKPOINT,
    WIND,
    RESPAWN,
    VICTORY,
    BUTTON,
    PUNCH_FOAM,
    GOAL,
    PUZZLE_MATCH
}

/**
 * 100% procedural original synthesizer for cheerful kids' music & sound effects.
 * Zero external copyrighted audio assets.
 */
class SoundEngine {

    private val sampleRate = 22050
    private var musicThread: Thread? = null

    @Volatile
    private var isMusicPlaying = false

    @Volatile
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                stopMusic()
            } else if (shouldPlayMusic) {
                startMusicLoop()
            }
        }

    @Volatile
    var sfxEnabled: Boolean = true

    @Volatile
    private var shouldPlayMusic = false

    // Original joyful C-major pentatonic / Lydian sky-adventure melody (MIDI note numbers)
    private val melodyNotes = intArrayOf(
        72, 76, 79, 84, 79, 76, 74, 77,
        76, 79, 81, 79, 76, 74, 72, 0,
        72, 76, 79, 86, 84, 81, 79, 76,
        74, 77, 81, 79, 76, 74, 72, 0
    )

    private val bassNotes = intArrayOf(
        48, 0, 55, 0, 52, 0, 55, 0,
        53, 0, 57, 0, 55, 0, 50, 0,
        48, 0, 55, 0, 57, 0, 52, 0,
        53, 0, 55, 0, 48, 0, 48, 0
    )

    fun setSceneActive(active: Boolean) {
        shouldPlayMusic = active
        if (active && musicEnabled) {
            startMusicLoop()
        } else {
            stopMusic()
        }
    }

    private fun startMusicLoop() {
        if (isMusicPlaying || !musicEnabled) return
        isMusicPlaying = true
        musicThread = thread(start = true, isDaemon = true, name = "GokadaMusicThread") {
            val stepDurationSec = 0.21
            val samplesPerStep = (sampleRate * stepDurationSec).toInt()
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(samplesPerStep * 2)

            var track: AudioTrack? = null
            try {
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()
                val pcm = ShortArray(samplesPerStep)
                var step = 0
                while (isMusicPlaying && musicEnabled) {
                    val mNote = melodyNotes[step % melodyNotes.size]
                    val bNote = bassNotes[step % bassNotes.size]
                    val mFreq = if (mNote > 0) midiToFreq(mNote) else 0.0
                    val bFreq = if (bNote > 0) midiToFreq(bNote) else 0.0

                    for (i in 0 until samplesPerStep) {
                        val t = i.toDouble() / sampleRate
                        val mEnv = exp(-t * 9.0) * (1.0 - exp(-t * 140.0))
                        val bEnv = exp(-t * 6.0) * (1.0 - exp(-t * 110.0))

                        val melodySample = if (mFreq > 0.0) {
                            (sin(2.0 * PI * mFreq * t) + 0.35 * sin(4.0 * PI * mFreq * t)) * mEnv * 0.16
                        } else 0.0

                        val bassSample = if (bFreq > 0.0) {
                            sin(2.0 * PI * bFreq * t) * bEnv * 0.14
                        } else 0.0

                        val mixed = ((melodySample + bassSample) * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcm[i] = mixed.toShort()
                    }
                    track.write(pcm, 0, pcm.size)
                    step++
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
                isMusicPlaying = false
            }
        }
    }

    fun stopMusic() {
        isMusicPlaying = false
        musicThread?.interrupt()
        musicThread = null
    }

    fun playSfx(effect: SoundEffect) {
        if (!sfxEnabled) return
        thread(start = true, isDaemon = true, name = "GokadaSfx") {
            val samples = when (effect) {
                SoundEffect.JUMP -> synthSweep(320.0, 680.0, 0.15, 0.32)
                SoundEffect.TRAMPOLINE -> synthSweep(240.0, 960.0, 0.24, 0.36)
                SoundEffect.STAR_SHARD -> synthChime(doubleArrayOf(880.0, 1174.66), 0.09, 0.28)
                SoundEffect.BIG_STAR -> synthChime(doubleArrayOf(659.25, 880.0, 1318.51), 0.11, 0.34)
                SoundEffect.CHECKPOINT -> synthChime(doubleArrayOf(523.25, 659.25, 783.99, 1046.50), 0.10, 0.32)
                SoundEffect.WIND -> synthWind(0.28, 0.18)
                SoundEffect.RESPAWN -> synthSweep(520.0, 340.0, 0.22, 0.22)
                SoundEffect.VICTORY -> synthChime(doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51), 0.14, 0.38)
                SoundEffect.BUTTON -> synthSweep(520.0, 640.0, 0.06, 0.20)
                SoundEffect.PUNCH_FOAM -> synthSweep(260.0, 120.0, 0.11, 0.30)
                SoundEffect.GOAL -> synthChime(doubleArrayOf(587.33, 739.99, 880.0, 1174.66), 0.12, 0.36)
                SoundEffect.PUZZLE_MATCH -> synthChime(doubleArrayOf(783.99, 1046.50), 0.10, 0.28)
            }
            playPcmOneShot(samples)
        }
    }

    private fun playPcmOneShot(pcm: ShortArray) {
        if (pcm.isEmpty()) return
        var track: AudioTrack? = null
        try {
            val bytes = pcm.size * 2
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L) / sampleRate + 35L)
        } catch (_: Throwable) {
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    private fun synthSweep(startHz: Double, endHz: Double, durSec: Double, gain: Double): ShortArray {
        val count = (sampleRate * durSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val frac = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * frac
            phase += 2.0 * PI * freq / sampleRate
            val env = (1.0 - frac) * (1.0 - exp(-i.toDouble() / 60.0))
            val s = (sin(phase) + 0.25 * sin(phase * 2.0)) * env * gain
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthChime(freqs: DoubleArray, noteDurSec: Double, gain: Double): ShortArray {
        val perNote = (sampleRate * noteDurSec).toInt()
        val out = ShortArray(perNote * freqs.size)
        for (n in freqs.indices) {
            val f = freqs[n]
            for (i in 0 until perNote) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 11.0) * (1.0 - exp(-t * 180.0))
                val s = (sin(2.0 * PI * f * t) + 0.3 * sin(4.0 * PI * f * t)) * env * gain
                out[n * perNote + i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    private fun synthWind(durSec: Double, gain: Double): ShortArray {
        val count = (sampleRate * durSec).toInt()
        val out = ShortArray(count)
        var last = 0.0
        var seed = 1234567
        for (i in 0 until count) {
            seed = seed * 1103515245 + 12345
            val white = ((seed ushr 16) and 0x7FFF) / 16384.0 - 1.0
            last = last * 0.88 + white * 0.12
            val frac = i.toDouble() / count
            val env = sin(PI * frac)
            val s = last * env * gain
            out[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun midiToFreq(midi: Int): Double {
        return 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
    }

    fun release() {
        shouldPlayMusic = false
        stopMusic()
    }
}
