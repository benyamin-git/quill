package com.benyamin.quill.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.benyamin.quill.AppContainer
import com.benyamin.quill.permissions.PermissionStatus
import com.benyamin.quill.ui.format.groupByDay
import com.benyamin.quill.ui.guide.GuideItem
import com.benyamin.quill.ui.guide.GuideScreen
import com.benyamin.quill.ui.history.HistorySheet
import com.benyamin.quill.ui.main.MainScreen
import com.benyamin.quill.ui.main.MainViewModel
import com.benyamin.quill.ui.settings.SettingsScreen
import com.benyamin.quill.ui.settings.SettingsViewModel
import com.benyamin.quill.ui.theme.QuillColors
import com.benyamin.quill.ui.theme.QuillTheme
import java.time.ZoneId

@Composable
fun QuillApp(
    container: AppContainer,
    onCopyCode: (String) -> Unit,
    status: PermissionStatus,
    requested: Set<GuideItem>,
    onRequest: (GuideItem) -> Unit,
    onOpenSettings: (GuideItem) -> Unit,
    onDefaultSms: () -> Unit,
) {
    QuillTheme {
        val nav = rememberNavController()
        var bypassed by rememberSaveable { mutableStateOf(false) }
        val start = remember { if (status.ready) "main" else "guide" }
        NavHost(navController = nav, startDestination = start) {
            composable("main") {
                LaunchedEffect(status.ready, bypassed) {
                    if (!status.ready && !bypassed) {
                        nav.replaceWith("guide")
                    }
                }
                val viewModel: MainViewModel = viewModel(
                    factory = MainViewModel.Factory(container.repository),
                )
                val state by viewModel.state.collectAsStateWithLifecycle()
                val now by viewModel.tick.collectAsStateWithLifecycle()
                val history by viewModel.history.collectAsStateWithLifecycle()
                var historyBankId by rememberSaveable { mutableStateOf<String?>(null) }
                MainScreen(
                    state = state,
                    now = now,
                    onSettings = { nav.navigate("settings") },
                    onHistory = { bankId ->
                        historyBankId = bankId
                        viewModel.openHistory(bankId)
                    },
                    onCopyCode = onCopyCode,
                )
                val bank = historyBankId?.let { id ->
                    state.balances.firstOrNull { it.bankId == id }
                }
                if (bank != null) {
                    HistorySheet(
                        bankLabel = bank.bankLabel,
                        balanceRial = bank.balanceRial,
                        groups = groupByDay(history, now, ZoneId.systemDefault()),
                        onDismiss = { historyBankId = null },
                    )
                }
            }
            composable("guide") {
                val fromSettings = nav.previousBackStackEntry?.destination?.route == "settings"
                GuideScreen(
                    status = status,
                    requested = requested,
                    fromSettings = fromSettings,
                    onRequest = onRequest,
                    onOpenSettings = onOpenSettings,
                    onContinue = {
                        bypassed = true
                        nav.replaceWith("main")
                    },
                    onBack = if (fromSettings) {
                        { nav.popBackStack() }
                    } else {
                        null
                    },
                )
            }
            composable("settings") {
                val viewModel: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.Factory(
                        container.repository,
                        container.settings,
                        container.permissions,
                    ),
                )
                val ui by viewModel.state.collectAsStateWithLifecycle()
                var confirmClear by rememberSaveable { mutableStateOf(false) }
                LifecycleResumeEffect(Unit) {
                    viewModel.refreshStatus()
                    onPauseOrDispose {}
                }
                SettingsScreen(
                    senders = ui.senders,
                    status = ui.status,
                    codeNotifications = ui.codeNotifications,
                    balanceNotifications = ui.balanceNotifications,
                    messageNotifications = ui.messageNotifications,
                    balanceCount = ui.balanceCount,
                    messageCount = ui.messageCount,
                    onBack = { nav.popBackStack() },
                    onAddSender = viewModel::addSender,
                    onRemoveSender = viewModel::removeSender,
                    onToggleCodes = viewModel::setCodeNotifications,
                    onToggleBalance = viewModel::setBalanceNotifications,
                    onToggleMessages = viewModel::setMessageNotifications,
                    onOpenGuide = { nav.navigate("guide") },
                    onClearHistory = { confirmClear = true },
                    onDefaultSms = onDefaultSms,
                )
                if (confirmClear) {
                    AlertDialog(
                        onDismissRequest = { confirmClear = false },
                        containerColor = QuillColors.Surface2,
                        titleContentColor = QuillColors.Text,
                        textContentColor = QuillColors.Text2,
                        title = { Text("Clear history?") },
                        text = {
                            Text(
                                "This removes balance events and contact messages. " +
                                    "Bank senders and settings stay.",
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    confirmClear = false
                                    viewModel.clearHistory()
                                },
                            ) {
                                Text("Clear", color = QuillColors.Loss)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { confirmClear = false }) {
                                Text("Cancel", color = QuillColors.Text2)
                            }
                        },
                    )
                }
            }
        }
    }
}

private fun NavHostController.replaceWith(route: String) {
    navigate(route) {
        popUpTo(graph.startDestinationId) { inclusive = true }
        launchSingleTop = true
    }
}
