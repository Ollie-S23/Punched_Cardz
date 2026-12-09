package com.example.punched_cardz.composables

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.example.punched_cardz.R
import com.example.punched_cardz.ui.theme.Punched_CardzTheme

/** Bottom bar from the wireframe: Home, three placeholder slots (diamonds), Settings. */
@Composable
fun HomeBottomBar(
    modifier: Modifier = Modifier,
    onHome: () -> Unit,
    onSlot: (Int) -> Unit,
    onSettings: () -> Unit,
) {
    NavigationBar(modifier = modifier) {
        NavigationBarItem(
            selected = true,
            onClick = onHome,
            icon = { Icon(Icons.Filled.Home, contentDescription = stringResource(R.string.nav_home)) },
        )
        repeat(3) { index ->
            NavigationBarItem(
                selected = false,
                onClick = { onSlot(index) },
                icon = { Text("◆") }, // placeholder for future destinations
            )
        }
        NavigationBarItem(
            selected = false,
            onClick = onSettings,
            icon = { Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.nav_settings)) },
        )
    }
}

@Preview(showBackground = true, name = "Home Bottom Bar")
@Composable
private fun HomeBottomBarPreview() {
    Punched_CardzTheme {
        HomeBottomBar(onHome = {}, onSlot = {}, onSettings = {})
    }
}
