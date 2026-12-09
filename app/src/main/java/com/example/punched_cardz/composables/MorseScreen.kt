package com.example.punched_cardz.composables

import android.content.ClipData
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.punched_cardz.R
import com.example.punched_cardz.morse.MorseCodec
import com.example.punched_cardz.morse.MorseGroup
import com.example.punched_cardz.morse.MorseLanguage
import com.example.punched_cardz.morse.MorseNumbers
import com.example.punched_cardz.morse.MorseOptions
import com.example.punched_cardz.morse.MorseOutput
import com.example.punched_cardz.playback.DEFAULT_REPEAT_SECONDS
import com.example.punched_cardz.playback.RepeatMode
import com.example.punched_cardz.ui.theme.Punched_CardzTheme
import kotlinx.coroutines.launch

// =================================================================================================
// 1. DATA CONTRACT / MODEL (Data In)
// =================================================================================================
data class MorseUiState(
    val isPlaying: Boolean = false,
    val isListening: Boolean = false,
    val isDecoding: Boolean = false,
    val decodedText: String = "",
    val message: String? = null,
)

private const val DEFAULT_WPM = 15f
private const val DEFAULT_HZ = 700f

/** Returns a function that copies plain text to the system clipboard. */
@Composable
internal fun rememberCopyToClipboard(): (String) -> Unit {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    return { text -> scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Morse", text))) } }
}

// =================================================================================================
// 2. SCREEN COMPOSABLE (UI + Events Out) - stateless, audio lives in MorseScreenHost
// =================================================================================================
@Composable
fun MorseScreen(
    state: MorseUiState,                         // ◄── Data In
    options: MorseOptions,
    onOptionsChange: (MorseOptions) -> Unit,
    output: MorseOutput,
    onOutputChange: (MorseOutput) -> Unit,
    repeatMode: RepeatMode,
    repeatSeconds: Int,
    onRepeatModeChange: (RepeatMode) -> Unit,
    onRepeatSecondsChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit,                          // ◄── Events Out
    onPlay: (text: String, wpm: Int, hz: Int) -> Unit,
    onStopPlay: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.morse_back))
            }
            Text(
                text = stringResource(R.string.morse_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
        }

        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.morse_tab_encode)) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.morse_tab_decode)) })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(stringResource(R.string.morse_tab_dictionary)) })
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OptionDropdown(
                label = stringResource(R.string.morse_language_label),
                options = MorseLanguage.entries,
                selected = options.language,
                optionLabel = { it.label },
                onSelect = { onOptionsChange(options.copy(language = it)) },
            )
            OptionDropdown(
                label = stringResource(R.string.morse_numbers_label),
                options = MorseNumbers.entries,
                selected = options.numbers,
                optionLabel = { it.label },
                onSelect = { onOptionsChange(options.copy(numbers = it)) },
            )
            if (options.numbers == MorseNumbers.CUT) {
                Text(stringResource(R.string.morse_cut_note), style = MaterialTheme.typography.bodySmall)
            }
            when (tab) {
                0 -> EncodePane(
                    state, options, output, onOutputChange,
                    repeatMode, repeatSeconds, onRepeatModeChange, onRepeatSecondsChange,
                    onPlay, onStopPlay,
                )
                1 -> DecodePane(state, options, onStartListening, onStopListening)
                else -> DictionaryPane(options)
            }
            state.message?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Text -> Morse symbols -> played tone. */
@Composable
private fun EncodePane(
    state: MorseUiState,
    options: MorseOptions,
    output: MorseOutput,
    onOutputChange: (MorseOutput) -> Unit,
    repeatMode: RepeatMode,
    repeatSeconds: Int,
    onRepeatModeChange: (RepeatMode) -> Unit,
    onRepeatSecondsChange: (Int) -> Unit,
    onPlay: (String, Int, Int) -> Unit, onStopPlay: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("SOS") }
    var wpm by rememberSaveable { mutableFloatStateOf(DEFAULT_WPM) }
    var hz by rememberSaveable { mutableFloatStateOf(DEFAULT_HZ) }
    val morse = MorseCodec.encode(text, options)
    val copy = rememberCopyToClipboard()
    val context = LocalContext.current
    val unrecognisedMessage = stringResource(R.string.morse_unrecognised)

    OutlinedTextField(
        value = text,
        onValueChange = { new ->
            // Warn when a character with no Morse code has just been typed or pasted.
            if (MorseCodec.unsupportedChars(new, options).size > MorseCodec.unsupportedChars(text, options).size) {
                Toast.makeText(context, unrecognisedMessage, Toast.LENGTH_SHORT).show()
            }
            text = new
        },
        label = { Text(stringResource(R.string.morse_text_label)) },
        modifier = Modifier.fillMaxWidth(),
    )
    Text(
        text = morse,
        style = MaterialTheme.typography.headlineSmall,
        modifier = Modifier.fillMaxWidth(),
    )
    Text(stringResource(R.string.morse_speed, wpm.toInt()))
    Slider(value = wpm, onValueChange = { wpm = it }, valueRange = 5f..25f)
    if (output.usesSound) {
        Text(stringResource(R.string.morse_pitch, hz.toInt()))
        Slider(value = hz, onValueChange = { hz = it }, valueRange = 300f..3000f)
    }
    OptionDropdown(
        label = stringResource(R.string.morse_output_label),
        options = MorseOutput.entries,
        selected = output,
        optionLabel = { it.label },
        onSelect = onOutputChange,
    )
    RepeatOptions(
        mode = repeatMode,
        seconds = repeatSeconds,
        onModeChange = onRepeatModeChange,
        onSecondsChange = onRepeatSecondsChange,
    )
    Button(
        onClick = { if (state.isPlaying) onStopPlay() else onPlay(text, wpm.toInt(), hz.toInt()) },
        enabled = state.isPlaying || morse.isNotEmpty(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(if (state.isPlaying) R.string.morse_stop else R.string.morse_play))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { copy(morse) }, enabled = morse.isNotEmpty(), modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.morse_copy))
        }
        TextButton(
            onClick = {
                wpm = DEFAULT_WPM; hz = DEFAULT_HZ
                onOutputChange(MorseOutput.SOUND)
                onRepeatModeChange(RepeatMode.ONCE)
                onRepeatSecondsChange(DEFAULT_REPEAT_SECONDS)
            },
            enabled = wpm != DEFAULT_WPM || hz != DEFAULT_HZ || output != MorseOutput.SOUND ||
                repeatMode != RepeatMode.ONCE || repeatSeconds != DEFAULT_REPEAT_SECONDS,
            modifier = Modifier.weight(1f),
        ) {
            Text(stringResource(R.string.morse_reset))
        }
    }
}

/** Microphone -> decoded text, plus decoding Morse typed in as text. */
@Composable
private fun DecodePane(state: MorseUiState, options: MorseOptions, onStart: () -> Unit, onStop: () -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    val copy = rememberCopyToClipboard()

    Button(
        onClick = { if (state.isListening) onStop() else onStart() },
        enabled = !state.isDecoding,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(if (state.isListening) R.string.morse_stop_listening else R.string.morse_listen))
    }
    when {
        state.isListening -> Text(stringResource(R.string.morse_listening))
        state.isDecoding -> Text(stringResource(R.string.morse_decoding))
        state.decodedText.isNotEmpty() -> {
            Text(stringResource(R.string.morse_decoded_audio), style = MaterialTheme.typography.labelLarge)
            Text(state.decodedText, style = MaterialTheme.typography.headlineSmall)
            OutlinedButton(onClick = { copy(state.decodedText) }) { Text(stringResource(R.string.morse_copy)) }
        }
    }

    HorizontalDivider()

    OutlinedTextField(
        value = typed,
        onValueChange = { typed = it },
        label = { Text(stringResource(R.string.morse_typed_label)) },
        supportingText = { Text(stringResource(R.string.morse_typed_hint)) },
        modifier = Modifier.fillMaxWidth(),
    )
    if (typed.isNotBlank()) {
        Text(stringResource(R.string.morse_decoded_text), style = MaterialTheme.typography.labelLarge)
        val typedResult = MorseCodec.decode(typed, options)
        Text(typedResult, style = MaterialTheme.typography.headlineSmall)
        OutlinedButton(onClick = { copy(typedResult) }) { Text(stringResource(R.string.morse_copy)) }
    }
}

/** Reference table for the chosen alphabet and number style, plus the timing rules. */
@Composable
private fun DictionaryPane(options: MorseOptions) {
    Text(stringResource(R.string.morse_dict_timing), style = MaterialTheme.typography.bodyMedium)
    MorseCodec.sections(options).forEach { section ->
        Text(stringResource(section.group.titleRes()), style = MaterialTheme.typography.titleMedium)
        section.entries.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth()) {
                pair.forEach { (label, symbols) -> DictionaryEntry(label, symbols, Modifier.weight(1f)) }
                if (pair.size == 1) Column(Modifier.weight(1f)) {} // keep the last odd row aligned
            }
        }
    }
}

private fun MorseGroup.titleRes(): Int = when (this) {
    MorseGroup.LETTERS -> R.string.morse_dict_letters
    MorseGroup.NATIVE -> R.string.morse_dict_native
    MorseGroup.NUMBERS -> R.string.morse_dict_numbers
    MorseGroup.PUNCTUATION -> R.string.morse_dict_punctuation
    MorseGroup.UNOFFICIAL -> R.string.morse_dict_unofficial
    MorseGroup.ACCENTED -> R.string.morse_dict_accented
    MorseGroup.PROSIGNS -> R.string.morse_dict_prosigns
}

@Composable
private fun DictionaryEntry(label: String, symbols: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(52.dp),
        )
        Text(text = symbols, style = MaterialTheme.typography.bodyLarge, fontFamily = FontFamily.Monospace)
    }
}

// =================================================================================================
// 3. PREVIEWS
// =================================================================================================
@Preview(showBackground = true, name = "Morse Screen")
@Composable
private fun MorseScreenPreview() {
    Punched_CardzTheme {
        Surface {
            MorseScreen(
                state = MorseUiState(decodedText = "HELLO"),
                options = MorseOptions(), onOptionsChange = {},
                output = MorseOutput.SOUND, onOutputChange = {},
                repeatMode = RepeatMode.ONCE, repeatSeconds = DEFAULT_REPEAT_SECONDS,
                onRepeatModeChange = {}, onRepeatSecondsChange = {},
                onBack = {}, onPlay = { _, _, _ -> }, onStopPlay = {},
                onStartListening = {}, onStopListening = {},
            )
        }
    }
}
