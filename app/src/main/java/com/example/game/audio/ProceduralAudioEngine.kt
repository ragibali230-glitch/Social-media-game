package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class ProceduralAudioEngine {
    private val sampleRate = 44100
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    var isMuted: Boolean = false

    @Volatile
    private var lastClackMs: Long = 0L

    private val clackBuffer: ShortArray by lazy { synthGlassClack() }
    private val launchBuffer: ShortArray by lazy { synthWhoosh() }
    private val chimeBuffer: ShortArray by lazy { synthChime(587.33) }
    private val safeBuzzBuffer: ShortArray by lazy { synthBuzz() }
    private val explosionBuffer: ShortArray by lazy { synthExplosion() }
    private val clearFanfareBuffer: ShortArray by lazy { synthFanfare() }
    private val failStingBuffer: ShortArray by lazy { synthFailSting() }

    fun preload() {
        executor.execute {
            clackBuffer.size
            launchBuffer.size
            chimeBuffer.size
            safeBuzzBuffer.size
            explosionBuffer.size
            clearFanfareBuffer.size
            failStingBuffer.size
        }
    }

    fun playClack(intensity: Float) {
        if (isMuted) return
        val now = System.currentTimeMillis()
        if (now - lastClackMs < 42L) return
        lastClackMs = now
        val clamped = intensity.coerceIn(0.18f, 1.0f)
        val pitchScale = 0.85f + clamped * 0.52f + (Random.nextFloat() - 0.5f) * 0.14f
        playBuffer(clackBuffer, gain = clamped * 0.65f, rateScale = pitchScale)
    }

    fun playLaunch() {
        if (isMuted) return
        playBuffer(launchBuffer, gain = 0.55f, rateScale = 1.0f)
    }

    fun playTargetChime(combo: Int) {
        if (isMuted) return
        val semitones = (combo - 1).coerceIn(0, 8)
        val rate = Math.pow(2.0, semitones / 12.0).toFloat()
        playBuffer(chimeBuffer, gain = 0.72f, rateScale = rate)
    }

    fun playSafeBuzz() {
        if (isMuted) return
        playBuffer(safeBuzzBuffer, gain = 0.70f, rateScale = 1.0f)
    }

    fun playExplosion() {
        if (isMuted) return
        playBuffer(explosionBuffer, gain = 0.90f, rateScale = 1.0f)
    }

    fun playLevelClear() {
        if (isMuted) return
        playBuffer(clearFanfareBuffer, gain = 0.80f, rateScale = 1.0f)
    }

    fun playLevelFail() {
        if (isMuted) return
        playBuffer(failStingBuffer, gain = 0.72f, rateScale = 1.0f)
    }

    fun release() {
        executor.shutdownNow()
    }

    private fun playBuffer(data: ShortArray, gain: Float, rateScale: Float) {
        executor.execute {
            runCatching {
                val byteCount = data.size * 2
                val playbackRate = (sampleRate * rateScale).toInt().coerceIn(16000, 96000)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(playbackRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(byteCount)
                    .build()

                track.write(data, 0, data.size)
                track.setVolume(gain.coerceIn(0f, 1f))
                track.play()
                val durationMs = ((data.size.toFloat() / playbackRate) * 1000f).toLong() + 40L
                Thread.sleep(durationMs.coerceAtMost(2400L))
                track.stop()
                track.release()
            }
        }
    }

    private fun synthGlassClack(): ShortArray {
        val len = (sampleRate * 0.14).toInt()
        val out = ShortArray(len)
        val rng = Random(42)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 42.0)
            val clickEnv = exp(-t * 160.0)
            val tone =
                sin(2.0 * PI * 1420.0 * t) * 0.55 +
                sin(2.0 * PI * 2780.0 * t) * 0.28 +
                sin(2.0 * PI * 4210.0 * t) * 0.17
            val noise = (rng.nextDouble() * 2.0 - 1.0) * clickEnv * 0.45
            val v = (tone * env + noise) * 0.72
            out[i] = toShort(v)
        }
        return out
    }

    private fun synthWhoosh(): ShortArray {
        val len = (sampleRate * 0.24).toInt()
        val out = ShortArray(len)
        val rng = Random(7)
        var lp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val p = t / 0.24
            val env = sin(PI * p) * exp(-p * 0.6)
            val freq = 180.0 + 420.0 * p
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.86 + noise * 0.14
            val sweep = sin(2.0 * PI * freq * t) * 0.25
            out[i] = toShort((lp * 0.75 + sweep) * env * 0.85)
        }
        return out
    }

    private fun synthChime(baseHz: Double): ShortArray {
        val len = (sampleRate * 0.55).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val env1 = exp(-t * 5.2)
            val env2 = exp(-t * 7.5)
            val s =
                sin(2.0 * PI * baseHz * t) * 0.45 * env1 +
                sin(2.0 * PI * baseHz * 1.498 * t) * 0.30 * env2 +
                sin(2.0 * PI * baseHz * 2.0 * t) * 0.25 * exp(-t * 9.5)
            out[i] = toShort(s * 0.80)
        }
        return out
    }

    private fun synthBuzz(): ShortArray {
        val len = (sampleRate * 0.42).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val env = (1.0 - t / 0.42).coerceAtLeast(0.0)
            val freq = 195.0 - 95.0 * (t / 0.42)
            val raw = sin(2.0 * PI * freq * t) + 0.5 * sin(2.0 * PI * freq * 2.0 * t)
            val clipped = raw.coerceIn(-0.85, 0.85)
            out[i] = toShort(clipped * env * 0.55)
        }
        return out
    }

    private fun synthExplosion(): ShortArray {
        val len = (sampleRate * 0.72).toInt()
        val out = ShortArray(len)
        val rng = Random(99)
        var lp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val boomEnv = exp(-t * 6.5)
            val sub = sin(2.0 * PI * (120.0 * exp(-t * 5.5) + 38.0) * t) * 0.72
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.78 + noise * 0.22
            val sparkle = sin(2.0 * PI * 980.0 * t) * exp(-t * 10.0) * 0.22
            out[i] = toShort((sub + lp * 0.75 + sparkle) * boomEnv * 0.88)
        }
        return out
    }

    private fun synthFanfare(): ShortArray {
        val notes = listOf(523.25 to 0.0, 659.25 to 0.11, 783.99 to 0.22, 1046.50 to 0.34)
        val len = (sampleRate * 1.15).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for ((hz, start) in notes) {
                val nt = t - start
                if (nt >= 0.0) {
                    val env = exp(-nt * 4.2) * (nt / 0.015).coerceAtMost(1.0)
                    sample += (sin(2.0 * PI * hz * nt) * 0.65 + sin(2.0 * PI * hz * 2.0 * nt) * 0.22) * env
                }
            }
            out[i] = toShort(sample * 0.38)
        }
        return out
    }

    private fun synthFailSting(): ShortArray {
        val notes = listOf(311.13 to 0.0, 277.18 to 0.18, 233.08 to 0.36)
        val len = (sampleRate * 0.88).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            var sample = 0.0
            for ((hz, start) in notes) {
                val nt = t - start
                if (nt >= 0.0) {
                    val env = exp(-nt * 3.8)
                    sample += (sin(2.0 * PI * hz * nt) * 0.6 + sin(2.0 * PI * hz * 1.5 * nt) * 0.25) * env
                }
            }
            out[i] = toShort(sample * 0.42)
        }
        return out
    }

    private fun toShort(v: Double): Short = (v.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort()
}
