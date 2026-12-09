package com.example.punched_cardz.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.punched_cardz.R
import com.example.punched_cardz.playback.RepeatMode
import com.example.punched_cardz.ui.theme.Punched_CardzTheme

/** Repeat dropdown, plus a duration slider when "For a set time" is chosen. Shared by Morse and GGWave. */
@Composable
fun RepeatOptions(
    mode: RepeatMode,
    seconds: Int,
    modifier: Modifier = Modifier,
    onModeChange: (RepeatMode) -> Unit,
    onSecondsChange: (Int) -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OptionDropdown(
            label = stringResource(R.string.repeat_label),
            options = RepeatMode.entries,
            selected = mode,
            optionLabel = { it.label },
            onSelect = onModeChange,
        )
        if (mode == RepeatMode.TIMED) {
            Text(stringResource(R.string.repeat_for, seconds))
            Slider(value = seconds.toFloat(), onValueChange = { onSecondsChange(it.toInt()) }, valueRange = 5f..300f)
            Text(stringResource(R.string.repeat_note), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Preview(showBackground = true, name = "Repeat Options")
@Composable
private fun RepeatOptionsPreview() {
    Punched_CardzTheme {
        Surface {
            RepeatOptions(mode = RepeatMode.TIMED, seconds = 30, onModeChange = {}, onSecondsChange = {})
        }
    }
}
