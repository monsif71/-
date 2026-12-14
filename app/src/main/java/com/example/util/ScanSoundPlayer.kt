package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.SoundPool
import androidx.annotation.RawRes
import com.example.R
import com.example.data.model.CheckInOutcome
import java.util.Collections
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ScanSoundType {
    CHECK_IN_BEEP,
    CHECK_OUT_BEEP,
    ALERT_TONE
}

/**
 * Plays organizer scan audio feedback:
 * - Check-In uses the custom bundled [R.raw.scan_check_in] MP3 clip.
 * - Check-Out uses the custom bundled [R.raw.scan_check_out] MP3 clip.
 * - Duplicate / unrecognized scans play a soft synthesized alert tone via [AudioTrack].
 */
class ScanSoundPlayer(context: Context? = null) {

    private val appContext: Context? = context?.applicationContext

    private val executor: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "idc-scan-sound").apply { isDaemon = true }
    }

    private val soundPool: SoundPool?
    private val loadedSoundIds: MutableSet<Int> = Collections.synchronizedSet(mutableSetOf())
    private val checkInSoundId: Int
    private val checkOutSoundId: Int

    private var activeStreamId: Int = 0
    private var activeMediaPlayer: MediaPlayer? = null
    private var activeTrack: AudioTrack? = null
    private var cleanupFuture: ScheduledFuture<*>? = null

    private val checkInSamples: ShortArray by lazy { buildCheckInBeepSamples() }
    private val checkOutSamples: ShortArray by lazy { buildCheckOutBeepSamples() }
    private val alertSamples: ShortArray by lazy { buildAlertToneSamples() }

    init {
        val ctx = appContext
        if (ctx != null) {
            val pool = runCatching {
                SoundPool.Builder()
                    .setMaxStreams(2)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .build()
            }.getOrNull()
            soundPool = pool
            if (pool != null) {
                pool.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) {
                        loadedSoundIds.add(sampleId)
                    }
                }
                checkInSoundId = runCatching { pool.load(ctx, R.raw.scan_check_in, 1) }.getOrDefault(0)
                checkOutSoundId = runCatching { pool.load(ctx, R.raw.scan_check_out, 1) }.getOrDefault(0)
            } else {
                checkInSoundId = 0
                checkOutSoundId = 0
            }
        } else {
            soundPool = null
            checkInSoundId = 0
            checkOutSoundId = 0
        }
    }

    fun playForOutcome(outcome: CheckInOutcome) {
        play(soundTypeForOutcome(outcome))
    }

    fun play(type: ScanSoundType) {
        if (executor.isShutdown) return
        runCatching {
            executor.execute {
                playOnAudioThread(type)
            }
        }
    }

    fun release() {
        runCatching {
            executor.execute {
                cleanupFuture?.cancel(false)
                cleanupFuture = null
                stopAllActivePlayback()
                loadedSoundIds.clear()
                runCatching { soundPool?.release() }
            }
        }
        executor.shutdown()
    }

    private fun playOnAudioThread(type: ScanSoundType) {
        cleanupFuture?.cancel(false)
        cleanupFuture = null
        stopAllActivePlayback()

        val rawResId = rawResForSoundType(type)
        if (rawResId != null && appContext != null) {
            val soundId = when (type) {
                ScanSoundType.CHECK_IN_BEEP -> checkInSoundId
                ScanSoundType.CHECK_OUT_BEEP -> checkOutSoundId
                ScanSoundType.ALERT_TONE -> 0
            }
            val pool = soundPool
            if (pool != null && soundId != 0 && loadedSoundIds.contains(soundId)) {
                val streamId = runCatching {
                    pool.play(soundId, 1f, 1f, 1, 0, 1f)
                }.getOrDefault(0)
                if (streamId != 0) {
                    activeStreamId = streamId
                    return
                }
            }
            if (playRawWithMediaPlayer(appContext, rawResId)) {
                return
            }
        }

        val samples = when (type) {
            ScanSoundType.CHECK_IN_BEEP -> checkInSamples
            ScanSoundType.CHECK_OUT_BEEP -> checkOutSamples
            ScanSoundType.ALERT_TONE -> alertSamples
        }
        val durationMs = (samples.size * 1000L) / SAMPLE_RATE_HZ
        playSamplesOnAudioThread(samples, durationMs)
    }

    private fun playRawWithMediaPlayer(context: Context, @RawRes resId: Int): Boolean {
        return runCatching {
            val player = MediaPlayer.create(context, resId) ?: return false
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            player.setOnCompletionListener { mp ->
                if (activeMediaPlayer === mp) {
                    activeMediaPlayer = null
                }
                runCatching { mp.release() }
            }
            player.setOnErrorListener { mp, _, _ ->
                if (activeMediaPlayer === mp) {
                    activeMediaPlayer = null
                }
                runCatching { mp.release() }
                true
            }
            activeMediaPlayer = player
            player.start()
            true
        }.getOrDefault(false)
    }

    private fun playSamplesOnAudioThread(samples: ShortArray, durationMs: Long) {
        runCatching {
            val bufferBytes = samples.size * Short.SIZE_BYTES
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE_HZ)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return
            }

            val written = track.write(samples, 0, samples.size)
            if (written <= 0) {
                track.release()
                return
            }

            activeTrack = track
            track.play()
            cleanupFuture = executor.schedule(
                {
                    if (activeTrack === track) {
                        releaseActiveTrack()
                    }
                },
                durationMs + 120L,
                TimeUnit.MILLISECONDS
            )
        }
    }

    private fun stopAllActivePlayback() {
        if (activeStreamId != 0) {
            runCatching { soundPool?.stop(activeStreamId) }
            activeStreamId = 0
        }
        val mp = activeMediaPlayer
        if (mp != null) {
            activeMediaPlayer = null
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        releaseActiveTrack()
    }

    private fun releaseActiveTrack() {
        val current = activeTrack ?: return
        activeTrack = null
        runCatching { current.stop() }
        runCatching { current.release() }
    }

    companion object {
        const val SAMPLE_RATE_HZ = 44_100

        fun soundTypeForOutcome(outcome: CheckInOutcome): ScanSoundType = when (outcome) {
            is CheckInOutcome.Success -> ScanSoundType.CHECK_IN_BEEP
            is CheckInOutcome.CheckedOut -> ScanSoundType.CHECK_OUT_BEEP
            is CheckInOutcome.Duplicate,
            is CheckInOutcome.NotCheckedIn,
            is CheckInOutcome.NotFound,
            is CheckInOutcome.Failure -> ScanSoundType.ALERT_TONE
        }

        @RawRes
        fun rawResForSoundType(type: ScanSoundType): Int? = when (type) {
            ScanSoundType.CHECK_IN_BEEP -> R.raw.scan_check_in
            ScanSoundType.CHECK_OUT_BEEP -> R.raw.scan_check_out
            ScanSoundType.ALERT_TONE -> null
        }

        /**
         * Fallback crisp single high-clarity scanner beep (~110 ms at 1175 Hz / D6).
         */
        fun buildCheckInBeepSamples(): ShortArray =
            synthesizeTone(
                frequencyHz = 1174.66,
                durationMs = 110,
                amplitude = 0.48,
                attackMs = 8,
                releaseMs = 24
            )

        /**
         * Fallback quick rising two-tone beep (~75 ms at 880 Hz -> 35 ms gap -> ~105 ms at 1319 Hz).
         */
        fun buildCheckOutBeepSamples(): ShortArray {
            val tone1 = synthesizeTone(
                frequencyHz = 880.0,
                durationMs = 75,
                amplitude = 0.44,
                attackMs = 8,
                releaseMs = 16
            )
            val gapSamples = (SAMPLE_RATE_HZ * 35) / 1000
            val tone2 = synthesizeTone(
                frequencyHz = 1318.51,
                durationMs = 105,
                amplitude = 0.48,
                attackMs = 8,
                releaseMs = 24
            )
            val combined = ShortArray(tone1.size + gapSamples + tone2.size)
            tone1.copyInto(combined, destinationOffset = 0)
            tone2.copyInto(combined, destinationOffset = tone1.size + gapSamples)
            return combined
        }

        /**
         * Soft low alert tone (~220 ms at 294 Hz / D4, lower amplitude & gentle envelope).
         */
        fun buildAlertToneSamples(): ShortArray =
            synthesizeTone(
                frequencyHz = 293.66,
                durationMs = 220,
                amplitude = 0.28,
                attackMs = 24,
                releaseMs = 60
            )

        private fun synthesizeTone(
            frequencyHz: Double,
            durationMs: Int,
            amplitude: Double,
            attackMs: Int,
            releaseMs: Int
        ): ShortArray {
            val totalSamples = ((SAMPLE_RATE_HZ * durationMs) / 1000).coerceAtLeast(1)
            val attackSamples = ((SAMPLE_RATE_HZ * attackMs) / 1000).coerceAtLeast(1)
            val releaseSamples = ((SAMPLE_RATE_HZ * releaseMs) / 1000).coerceAtLeast(1)
            val output = ShortArray(totalSamples)
            val twoPiFreq = 2.0 * PI * frequencyHz

            for (i in 0 until totalSamples) {
                val envelope = when {
                    i < attackSamples -> i.toDouble() / attackSamples
                    i >= totalSamples - releaseSamples -> {
                        val remaining = (totalSamples - 1 - i).coerceAtLeast(0)
                        remaining.toDouble() / releaseSamples
                    }
                    else -> 1.0
                }
                val sampleVal = sin(twoPiFreq * i / SAMPLE_RATE_HZ) * amplitude * envelope
                output[i] = (sampleVal * Short.MAX_VALUE)
                    .roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
            return output
        }
    }
}
