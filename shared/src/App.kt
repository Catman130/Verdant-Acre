package com.example.verdantacre

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.verdantacre.game.GameViewModel
import com.example.verdantacre.ui.FarmScreen
import org.jetbrains.compose.reload.DevelopmentEntryPoint

@Composable
@Preview
@DevelopmentEntryPoint
fun App() {
    val viewModel = viewModel { GameViewModel() }

    DisposableEffect(Unit) {
        val now = getCurrentTimeMillis()
        val lastSaved = viewModel.uiState.value.lastSavedTimestampMillis
        if (lastSaved > 0L) {
            viewModel.processOfflineTime(lastSaved, now)
        }
        onDispose {
            // State persistence hook
        }
    }

    MaterialTheme {
        FarmScreen(viewModel = viewModel)
    }
}
