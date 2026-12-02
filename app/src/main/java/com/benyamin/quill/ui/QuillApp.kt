package com.benyamin.quill.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.benyamin.quill.AppContainer
import com.benyamin.quill.ui.main.MainScreen
import com.benyamin.quill.ui.main.MainViewModel
import com.benyamin.quill.ui.theme.QuillColors
import com.benyamin.quill.ui.theme.QuillTheme

@Composable
fun QuillApp(container: AppContainer, onCopyCode: (String) -> Unit) {
    QuillTheme {
        val nav = rememberNavController()
        NavHost(navController = nav, startDestination = "main") {
            composable("main") {
                val viewModel: MainViewModel = viewModel(
                    factory = MainViewModel.Factory(container.repository),
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                val now by viewModel.tick.collectAsStateWithLifecycle()
                MainScreen(
                    state = state,
                    now = now,
                    onSettings = { nav.navigate("settings") },
                    onHistory = {},
                    onCopyCode = onCopyCode,
                )
            }
            composable("settings") { Placeholder("Settings") }
            composable("guide") { Placeholder("Permissions") }
        }
    }
}

@Composable
private fun Placeholder(title: String) {
    Box(
        Modifier
            .fillMaxSize()
            .background(QuillColors.Background)
            .statusBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, color = QuillColors.Text2)
    }
}
