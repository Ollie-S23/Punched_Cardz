package com.example.punched_cardz.composables

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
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
import com.example.punched_cardz.morse.MorseDecoder
import com.example.punched_cardz.morse.MorseLanguage
import com.example.punched_cardz.morse.MorseNumbers
import com.example.punched_cardz.morse.MorseOptions
import com.example.punched_cardz.morse.MorseOutput
import com.example.punched_cardz.morse.MorsePlayer
import com.example.punched_cardz.morse.MorseRecorder
import com.example.punched_cardz.morse.MorseSynth
import com.example.punched_cardz.morse.MorseTorch
import com.example.punched_cardz.playback.DEFAULT_REPEAT_SECONDS
import com.example.punched_cardz.playback.RepeatMode
import com.example.punched_cardz.playback.playRepeated
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Holds the audio side effects (speaker, microphone, permission) for [MorseScreen].
 * Coroutines are tied to the composition, so leaving the screen stops playback and recording.
 */
@Composable
fun MorseScreenHost(modifier: Modifier = Modifier, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recorder = remember { MorseRecorder() }
    var state by remember { mutableStateOf(MorseUiState()) }
    var playJob by remember { mutableStateOf<Job?>(null) }
    var language by rememberSaveable { mutableStateOf(MorseLanguage.INTERNATIONAL) }
    var numbers by rememberSaveable { mutableStateOf(MorseNumbers.STANDARD) }
    var output by rememberSaveable { mutableStateOf(MorseOutput.SOUND) }
    var repeatMode by rememberSaveable { mutableStateOf(RepeatMode.ONCE) }
    var repeatSeconds by rememberSaveable { mutableIntStateOf(DEFAULT_REPEAT_SECONDS) }
    val options = MorseOptions(language, numbers)

    val micDenied = stringResource(R.string.morse_mic_denied)
    val micFailed = stringResource(R.string.morse_mic_failed)
    val noFlash = stringResource(R.string.morse_no_flash)
    val flashFailed = stringResource(R.string.morse_flash_failed)

    fun startListening() {
        state = state.copy(isListening = true, decodedText = "", message = null)
        recorder.start(scope, onFailed = { state = state.copy(isListening = false, message = micFailed) })
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startListening() else state = state.copy(message = micDenied)
    }

    MorseScreen(
        state = state,
        options = options,
        onOptionsChange = { language = it.language; numbers = it.numbers },
        output = output,
        onOutputChange = { output = it },
        repeatMode = repeatMode,
        repeatSeconds = repeatSeconds,
        onRepeatModeChange = { repeatMode = it },
        onRepeatSecondsChange = { repeatSeconds = it },
        modifier = modifier,
        onBack = onBack,
        onPlay = { text, wpm, hz ->
            playJob = scope.launch {
                state = state.copy(isPlaying = true, message = null)
                try {
                    if (output.usesTorch && MorseTorch.cameraId(context) == null) {
                        state = state.copy(message = noFlash)
                        return@launch
                    }
                    val audio = if (output.usesSound) {
                        withContext(Dispatchers.Default) { MorseSynth.synthesize(text, wpm, hz.toDouble(), options = options) }
                    } else {
                        null
                    }
                    val events = MorseSynth.timeline(text, options)
                    // Pause seven dots between repeats (a word gap), on top of the audio's own padding.
                    playRepeated(repeatMode, repeatSeconds, gapMillis = MorseSynth.dotMillis(wpm) * 7) {
                        coroutineScope {
                            if (audio != null) launch { MorsePlayer.play(audio) }
                            if (output.usesTorch) launch {
                                if (audio != null) delay(MorseSynth.PAD_MILLIS) // audio starts with a short silence
                                MorseTorch.blink(context, events, MorseSynth.dotMillis(wpm))
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    state = state.copy(message = e.message ?: flashFailed)
                } finally {
                    state = state.copy(isPlaying = false)
                }
            }
        },
        onStopPlay = { playJob?.cancel() },
        onStartListening = {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (granted) startListening() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        },
        onStopListening = {
            scope.launch {
                state = state.copy(isListening = false, isDecoding = true)
                val samples = recorder.stop()
                val text = withContext(Dispatchers.Default) { MorseDecoder.decode(samples, options = options) }
                state = state.copy(isDecoding = false, decodedText = text)
            }
        },
    )
}
