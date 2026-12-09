package com.example.punched_cardz.morse

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.max

/** Plays PCM through the speaker. Cancel the calling coroutine to stop early. */
object MorsePlayer {
    suspend fun play(samples: ShortArray, sampleRate: Int = MorseSynth.SAMPLE_RATE) {
        if (samples.isEmpty()) return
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
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(samples, 0, samples.size)
            track.play()
            val deadline = System.nanoTime() + (samples.size * 1000L / sampleRate + 1000L) * 1_000_000L
            while (track.playbackHeadPosition < samples.size && System.nanoTime() < deadline) delay(20)
        } finally {
            runCatching { track.stop() }
            track.release()
        }
    }
}

/** Records the microphone (16-bit mono) until [stop] is called, then hands back the samples. */
class MorseRecorder(private val sampleRate: Int = MorseSynth.SAMPLE_RATE) {
    private var data = ShortArray(sampleRate * 10)
    private var size = 0
    private var job: Job? = null

    /** Caller must already hold the RECORD_AUDIO permission. */
    @SuppressLint("MissingPermission")
    fun start(scope: CoroutineScope, onFailed: () -> Unit = {}) {
        size = 0
        job = scope.launch(Dispatchers.IO) {
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            val rec = AudioRecord(
                MediaRecorder.AudioSource.MIC, sampleRate,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                max(minBuf, 4096) * 2,
            )
            if (rec.state != AudioRecord.STATE_INITIALIZED) {
                rec.release()
                onFailed()
                return@launch
            }
            try {
                rec.startRecording()
                val chunk = ShortArray(2048)
                while (isActive && size < MAX_SAMPLES) {
                    val n = rec.read(chunk, 0, chunk.size)
                    if (n < 0) break
                    if (n > 0) append(chunk, n)
                }
            } finally {
                runCatching { rec.stop() }
                rec.release()
            }
        }
    }

    /** Stops recording and returns everything captured. */
    suspend fun stop(): ShortArray {
        job?.cancelAndJoin()
        job = null
        return data.copyOf(size)
    }

    private fun append(chunk: ShortArray, n: Int) {
        if (size + n > data.size) data = data.copyOf(max(data.size * 2, size + n))
        System.arraycopy(chunk, 0, data, size, n)
        size += n
    }

    private companion object {
        const val MAX_SAMPLES = MorseSynth.SAMPLE_RATE * 120 // cap a recording at 2 minutes
    }
}
