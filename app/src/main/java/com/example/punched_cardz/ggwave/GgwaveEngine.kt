package com.example.punched_cardz.ggwave

import io.github.moreflow.ggwave.GgwaveConfig
import io.github.moreflow.ggwave.GgwaveProtocol
import io.github.moreflow.ggwave.GgwaveSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Thin wrapper around the ggwave-kmp library, so the rest of the app never touches it directly.
 *
 * The library fixes the volume when a session is created and allows only one session per process,
 * so this class recreates the session when the volume changes and mirrors its flows.
 * Receiving detects every protocol automatically; the protocol only matters when sending.
 */
class GgwaveEngine(private val scope: CoroutineScope) {
    private var session: GgwaveSession? = null
    private var sessionVolume = -1
    private var bridge: List<Job> = emptyList()

    private val _isPlaying = MutableStateFlow(false)
    private val _isCapturing = MutableStateFlow(false)
    private val _level = MutableStateFlow(0f)
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    private val _errors = MutableSharedFlow<String>(extraBufferCapacity = 4)

    val isPlaying: StateFlow<Boolean> = _isPlaying
    val isCapturing: StateFlow<Boolean> = _isCapturing
    /** Microphone input peak, 0..1. */
    val level: StateFlow<Float> = _level
    val messages: SharedFlow<String> = _messages
    val errors: SharedFlow<String> = _errors

    /** Plays [text] as sound. Suspends until playback finishes; cancel the caller to stop early. */
    suspend fun send(text: String, protocol: GgwaveProtocol, volume: Int) {
        ensureSession(volume).send(text, protocol)
    }

    /** Starts listening. The caller must already hold the RECORD_AUDIO permission. */
    fun startCapture(volume: Int) {
        ensureSession(volume).startCapture()
    }

    fun stopCapture() {
        session?.stopCapture()
    }

    fun close() {
        closeSession()
    }

    private fun ensureSession(volume: Int): GgwaveSession {
        session?.let { if (sessionVolume == volume) return it }
        val wasCapturing = _isCapturing.value
        closeSession()
        val created = GgwaveSession.create(GgwaveConfig(volume = volume))
        session = created
        sessionVolume = volume
        bridge = listOf(
            scope.launch { created.receivedMessages.collect { _messages.emit(it) } },
            scope.launch { created.captureErrors.collect { _errors.emit(it.message ?: "Audio error") } },
            scope.launch { created.captureLevel.collect { _level.value = it } },
            scope.launch { created.isCapturing.collect { _isCapturing.value = it } },
            scope.launch { created.isPlaying.collect { _isPlaying.value = it } },
        )
        if (wasCapturing) created.startCapture() // keep listening across a volume change
        return created
    }

    private fun closeSession() {
        bridge.forEach { it.cancel() }
        bridge = emptyList()
        runCatching { session?.close() }
        session = null
        sessionVolume = -1
        _isPlaying.value = false
        _isCapturing.value = false
        _level.value = 0f
    }
}
