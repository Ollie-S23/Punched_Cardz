package com.example.punched_cardz.composables

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.punched_cardz.ui.theme.Punched_CardzTheme

/** A single rounded, coloured square on the home grid. */
@Composable
fun HomeTileCard(
    tile: HomeTile,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(28.dp))
            .background(tile.color)
            .clickable(onClick = onClick),
    ) {
        Text(
            text = tile.title,
            color = Color.Black,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(showBackground = true, name = "Home Tile Card")
@Composable
private fun HomeTileCardPreview() {
    Punched_CardzTheme {
        Surface {
            HomeTileCard(tile = HomeTile("morse", "Morse Code", Color(0xFFE60000)), onClick = {})
        }
    }
}
