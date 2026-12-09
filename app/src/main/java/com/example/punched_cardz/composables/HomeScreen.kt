package com.example.punched_cardz.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.punched_cardz.R
import com.example.punched_cardz.ui.theme.Punched_CardzTheme

// =================================================================================================
// 1. DATA CONTRACT / MODEL (Data In)
// =================================================================================================
/** One coloured tile on the home grid. [id] identifies which tool to open. */
data class HomeTile(
    val id: String,
    val title: String,
    val color: Color,
)

/** Placeholder tiles matching the wireframe until the real tool screens exist. */
val defaultHomeTiles = listOf(
    HomeTile("morse", "Morse Code", Color(0xFFE60000)),
    HomeTile("ggwave", "GGWave", Color(0xFF3388FF)),
    HomeTile("ip", "IP\nNetworks", Color(0xFF44C300)),
    HomeTile("currency", "Currency", Color(0xFFF8EE00)),
    HomeTile("tbd1", "...", Color(0xFF9A12DA)),
    HomeTile("tbd2", "...", Color(0xFFE60000)),
)

// =================================================================================================
// 2. SCREEN COMPOSABLES (UI + Events Out)
// =================================================================================================
@Composable
fun HomeScreen(
    tiles: List<HomeTile>,                 // ◄── Data In
    modifier: Modifier = Modifier,
    onOpenTile: (String) -> Unit,          // ◄── Event Out (tile id)
) {
    Column(modifier = modifier.fillMaxSize()) {
        // Header bar (grey strip in the wireframe)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.home_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(16.dp),
            )
        }

        // 2-column grid of rounded tiles
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(tiles, key = { it.id }) { tile ->
                HomeTileCard(tile = tile, onClick = { onOpenTile(tile.id) })
            }
        }
    }
}

// =================================================================================================
// 3. PREVIEWS
// =================================================================================================
@Preview(showBackground = true, name = "Home Screen")
@Composable
private fun HomeScreenPreview() {
    Punched_CardzTheme {
        Surface {
            HomeScreen(tiles = defaultHomeTiles, onOpenTile = {})
        }
    }
}
