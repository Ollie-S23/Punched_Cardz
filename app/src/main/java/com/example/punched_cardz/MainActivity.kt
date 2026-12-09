package com.example.punched_cardz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.punched_cardz.composables.HomeBottomBar
import com.example.punched_cardz.composables.GgwaveScreenHost
import com.example.punched_cardz.composables.HomeScreen
import com.example.punched_cardz.composables.MorseScreenHost
import com.example.punched_cardz.composables.defaultHomeTiles
import com.example.punched_cardz.ui.theme.Punched_CardzTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Punched_CardzTheme {
                // Simple screen switch until navigation-compose routes are added (id of the open tool, or null = home).
                var openTool by rememberSaveable { mutableStateOf<String?>(null) }
                BackHandler(enabled = openTool != null) { openTool = null }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        HomeBottomBar(
                            onHome = { openTool = null },
                            onSlot = {},
                            onSettings = {},
                        )
                    },
                ) { innerPadding ->
                    val contentModifier = Modifier.padding(innerPadding)
                    when (openTool) {
                        "morse" -> MorseScreenHost(modifier = contentModifier, onBack = { openTool = null })
                        "ggwave" -> GgwaveScreenHost(modifier = contentModifier, onBack = { openTool = null })
                        else -> HomeScreen(
                            tiles = defaultHomeTiles,
                            modifier = contentModifier,
                            onOpenTile = { id -> if (id == "morse" || id == "ggwave") openTool = id },
                        )
                    }
                }
            }
        }
    }
}
