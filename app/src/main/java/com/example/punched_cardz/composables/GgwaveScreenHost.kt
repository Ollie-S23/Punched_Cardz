package com.example.punched_cardz.composables

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.example.punched_cardz.R
import com.example.punched_cardz.ggwave.GgwaveEngine
import com.example.punched_cardz.playback.DEFAULT_REPEAT_SECONDS
import com.example.punched_cardz.playback.RepeatMode
import com.example.punched_cardz.playback.playRepeated
import io.github.moreflow.ggwave.GgwaveProtocol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Holds the audio side effects (speaker, microphone, permission) for [GgwaveScreen].
 * Leaving the screen closes the GGWave session, which stops sending and listening.
 */
@Composable
fun GgwaveScreenHost(modifier: Modifier = Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { GgwaveEngine(scope) }
    var state by remember { mutableStateOf(GgwaveUiState()) }
    var sendJob by remember { mutableStateOf<Job?>(null) }
    var protocol by rememberSaveable { mutableStateOf(GgwaveProtocol.AudibleFast) }
    var volume by rememberSaveable { mutableIntStateOf(100) }
    var repeatMode by rememberSaveable { mutableStateOf(RepeatMode.ONCE) }
    var repeatSeconds by rememberSaveable { mutableIntStateOf(DEFAULT_REPEAT_SECONDS) }

    val sendFailed = stringResource(R.string.ggwave_send_failed)
    val listenFailed = stringResource(R.string.ggwave_listen_failed)
    val micDenied = stringResource(R.string.ggwave_mic_denied)

    // Mirror the engine's flows into UI state.
    LaunchedEffect(engine) {
        launch { engine.isCapturing.collect { state = state.copy(isListening = it) } }
        launch { engine.level.collect { state = state.copy(level = it) } }
        launch { engine.messages.collect { state = state.copy(received = listOf(it) + state.received) } }
        launch { engine.errors.collect { state = state.copy(message = it) } }
    }
    DisposableEffect(engine) { onDispose { engine.close() } }

    fun startListening() {
        state = state.copy(message = null)
        try {
            engine.startCapture(volume)
        } catch (e: Exception) {
            state = state.copy(message = e.message ?: listenFailed)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startListening() else state = state.copy(message = micDenied)
    }

    GgwaveScreen(
        state = state,
        protocol = protocol,
        volume = volume,
        modifier = modifier,
        onProtocolChange = { protocol = it },
        onVolumeChange = { volume = it },
        repeatMode = repeatMode,
        repeatSeconds = repeatSeconds,
        onRepeatModeChange = { repeatMode = it },
        onRepeatSecondsChange = { repeatSeconds = it },
        onBack = onBack,
        onSend = { text ->
            state = state.copy(message = null, isPlaying = true)
            sendJob = scope.launch {
                try {
                    // Two seconds of quiet between repeats so a listener can tell messages apart.
                    playRepeated(repeatMode, repeatSeconds, gapMillis = 2000) {
                        engine.send(text, protocol, volume)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    state = state.copy(message = e.message ?: sendFailed)
                } finally {
                    state = state.copy(isPlaying = false)
                }
            }
        },
        onStopSend = { sendJob?.cancel() },
        onStartListening = {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) startListening() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        },
        onStopListening = { engine.stopCapture() },
        onClearReceived = { state = state.copy(received = emptyList()) },
    )
}
