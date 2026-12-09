package com.example.punched_cardz.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.punched_cardz.R
import com.example.punched_cardz.ggwave.friendlyProtocolName
import com.example.punched_cardz.ggwave.utf8Size
import com.example.punched_cardz.playback.DEFAULT_REPEAT_SECONDS
import com.example.punched_cardz.playback.RepeatMode
import com.example.punched_cardz.ui.theme.Punched_CardzTheme
import io.github.moreflow.ggwave.GgwaveProtocol

// =================================================================================================
// 1. DATA CONTRACT / MODEL (Data In)
// =================================================================================================
data class GgwaveUiState(
    val isPlaying: Boolean = false,
    val isListening: Boolean = false,
    val level: Float = 0f,                    // microphone input peak, 0..1
    val received: List<String> = emptyList(), // newest first
    val message: String? = null,
)

// =================================================================================================
// 2. SCREEN COMPOSABLE (UI + Events Out) - stateless, audio lives in GgwaveScreenHost
// =================================================================================================
@Composable
fun GgwaveScreen(
    state: GgwaveUiState,                        // ◄── Data In
    protocol: GgwaveProtocol,
    volume: Int,
    modifier: Modifier = Modifier,
    onProtocolChange: (GgwaveProtocol) -> Unit,  // ◄── Events Out
    onVolumeChange: (Int) -> Unit,
    repeatMode: RepeatMode,
    repeatSeconds: Int,
    onRepeatModeChange: (RepeatMode) -> Unit,
    onRepeatSecondsChange: (Int) -> Unit,
    onBack: () -> Unit,
    onSend: (String) -> Unit,
    onStopSend: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onClearReceived: () -> Unit,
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
                text = stringResource(R.string.ggwave_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
        }

        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.ggwave_tab_send)) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.ggwave_tab_receive)) })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(stringResource(R.string.ggwave_tab_about)) })
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (tab) {
                0 -> SendPane(
                    state, protocol, volume, onProtocolChange, onVolumeChange,
                    repeatMode, repeatSeconds, onRepeatModeChange, onRepeatSecondsChange,
                    onSend, onStopSend,
                )
                1 -> ReceivePane(state, onStartListening, onStopListening, onClearReceived)
                else -> AboutPane()
            }
            state.message?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun SendPane(
    state: GgwaveUiState,
    protocol: GgwaveProtocol,
    volume: Int,
    onProtocolChange: (GgwaveProtocol) -> Unit,
    onVolumeChange: (Int) -> Unit,
    repeatMode: RepeatMode,
    repeatSeconds: Int,
    onRepeatModeChange: (RepeatMode) -> Unit,
    onRepeatSecondsChange: (Int) -> Unit,
    onSend: (String) -> Unit,
    onStopSend: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("Hello") }

    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        label = { Text(stringResource(R.string.ggwave_message_label)) },
        supportingText = { Text(stringResource(R.string.ggwave_bytes, utf8Size(text))) },
        modifier = Modifier.fillMaxWidth(),
    )
    OptionDropdown(
        label = stringResource(R.string.ggwave_protocol_label),
        options = GgwaveProtocol.entries,
        selected = protocol,
        optionLabel = { friendlyProtocolName(it.name) },
        onSelect = onProtocolChange,
    )
    if (protocol.name.startsWith("Ultrasound")) {
        Text(stringResource(R.string.ggwave_ultrasound_note), style = MaterialTheme.typography.bodySmall)
    }
    Text(stringResource(R.string.ggwave_volume, volume))
    Slider(value = volume.toFloat(), onValueChange = { onVolumeChange(it.toInt()) }, valueRange = 0f..100f)
    RepeatOptions(
        mode = repeatMode,
        seconds = repeatSeconds,
        onModeChange = onRepeatModeChange,
        onSecondsChange = onRepeatSecondsChange,
    )
    Button(
        onClick = { if (state.isPlaying) onStopSend() else onSend(text) },
        enabled = state.isPlaying || text.isNotBlank(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(if (state.isPlaying) R.string.ggwave_stop_send else R.string.ggwave_send))
    }
}

@Composable
private fun ReceivePane(
    state: GgwaveUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onClear: () -> Unit,
) {
    val copy = rememberCopyToClipboard()

    Button(
        onClick = { if (state.isListening) onStop() else onStart() },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(if (state.isListening) R.string.ggwave_stop_listen else R.string.ggwave_listen))
    }
    if (state.isListening) {
        Text(stringResource(R.string.ggwave_listening), style = MaterialTheme.typography.bodyMedium)
        LinearProgressIndicator(progress = { state.level.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
    }

    HorizontalDivider()

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.ggwave_received),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onClear, enabled = state.received.isNotEmpty()) {
            Text(stringResource(R.string.ggwave_clear))
        }
    }
    if (state.received.isEmpty()) {
        Text(stringResource(R.string.ggwave_none_yet), style = MaterialTheme.typography.bodyMedium)
    }
    state.received.forEach { message ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(message, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = { copy(message) }) { Text(stringResource(R.string.ggwave_copy)) }
        }
    }
}

@Composable
private fun AboutPane() {
    Text(stringResource(R.string.ggwave_about), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.ggwave_about_protocols), style = MaterialTheme.typography.bodyMedium)
}

// =================================================================================================
// 3. PREVIEWS
// =================================================================================================
@Preview(showBackground = true, name = "GGWave Screen")
@Composable
private fun GgwaveScreenPreview() {
    Punched_CardzTheme {
        Surface {
            GgwaveScreen(
                state = GgwaveUiState(received = listOf("Hello from another phone")),
                protocol = GgwaveProtocol.AudibleFast,
                volume = 50,
                onProtocolChange = {}, onVolumeChange = {}, onBack = {},
                repeatMode = RepeatMode.ONCE, repeatSeconds = DEFAULT_REPEAT_SECONDS,
                onRepeatModeChange = {}, onRepeatSecondsChange = {},
                onSend = {}, onStopSend = {}, onStartListening = {}, onStopListening = {}, onClearReceived = {},
            )
        }
    }
}
