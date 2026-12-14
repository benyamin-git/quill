package com.benyamin.quill.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.benyamin.quill.AppContainer
import com.benyamin.quill.ComposeRequest
import com.benyamin.quill.notify.copyMessage
import com.benyamin.quill.permissions.PermissionStatus
import com.benyamin.quill.ui.components.QuillBottomBar
import com.benyamin.quill.ui.components.QuillTab
import com.benyamin.quill.ui.format.groupByDay
import com.benyamin.quill.ui.guide.GuideItem
import com.benyamin.quill.ui.guide.GuideScreen
import com.benyamin.quill.ui.history.HistorySheet
import com.benyamin.quill.ui.main.MainScreen
import com.benyamin.quill.ui.main.MainViewModel
import com.benyamin.quill.ui.messages.ConversationScreen
import com.benyamin.quill.ui.messages.ConversationViewModel
import com.benyamin.quill.ui.messages.MessagesEvent
import com.benyamin.quill.ui.messages.MessagesScreen
import com.benyamin.quill.ui.messages.MessagesViewModel
import com.benyamin.quill.ui.messages.NewMessageScreen
import com.benyamin.quill.ui.messages.NewMessageViewModel
import com.benyamin.quill.ui.settings.SettingsScreen
import com.benyamin.quill.ui.settings.SettingsViewModel
import com.benyamin.quill.ui.theme.QuillColors
import com.benyamin.quill.ui.theme.QuillTheme
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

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
        val context = LocalContext.current
        var bypassed by rememberSaveable { mutableStateOf(false) }
        val start = remember { if (status.ready) "main" else "guide" }
        val entry by nav.currentBackStackEntryAsState()
        val route = entry?.destination?.route
        val unread by produceState(0, route) {
            container.repository.revision.collect {
                value = container.messaging.unreadCount()
            }
        }
        val openThreadRequest by container.openThread.collectAsStateWithLifecycle()
        LaunchedEffect(openThreadRequest, status.ready, bypassed) {
            if (!status.ready && !bypassed) return@LaunchedEffect
            val threadId = openThreadRequest ?: return@LaunchedEffect
            container.openThread.value = null
            nav.navigate("conversation/$threadId?address=") {
                launchSingleTop = true
            }
        }
        val composeRequest by container.composeRequest.collectAsStateWithLifecycle()
        LaunchedEffect(composeRequest, status.ready, bypassed) {
            if (!status.ready && !bypassed) return@LaunchedEffect
            val request = composeRequest ?: return@LaunchedEffect
            container.composeRequest.value = null
            val body = request.body.orEmpty()
            if (request.address.isBlank()) {
                nav.navigate("new-message?address=&body=${Uri.encode(body)}")
            } else {
                val threadId = withContext(Dispatchers.IO) {
                    container.messaging.threadIdFor(request.address)
                }
                if (threadId != null) {
                    nav.navigate(
                        "conversation/$threadId" +
                            "?address=${Uri.encode(request.address)}" +
                            "&body=${Uri.encode(body)}",
                    )
                } else {
                    nav.navigate(
                        "new-message?address=${Uri.encode(request.address)}" +
                            "&body=${Uri.encode(body)}",
                    )
                }
            }
        }
        Column(Modifier.fillMaxSize()) {
            NavHost(
                navController = nav,
                startDestination = start,
                modifier = Modifier.weight(1f),
            ) {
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
                composable("messages") {
                    val viewModel: MessagesViewModel = viewModel(
                        factory = MessagesViewModel.Factory(
                            store = container.messaging,
                            blockedSenders = container.blockedSenders,
                            threadSims = container.threadSims,
                            notifier = container.notifier,
                            repository = container.repository,
                        ),
                    )
                    val state by viewModel.state.collectAsStateWithLifecycle()
                    LifecycleResumeEffect(Unit) {
                        viewModel.refresh()
                        onPauseOrDispose {}
                    }
                    MessagesScreen(
                        state = state,
                        readOnly = status.readOnly,
                        onFilter = viewModel::setFilter,
                        onSearch = viewModel::startSearch,
                        onQuery = viewModel::setQuery,
                        onCloseSearch = viewModel::closeSearch,
                        onMore = { nav.navigate("settings") },
                        onBlock = viewModel::block,
                        onUnblock = viewModel::unblock,
                        onDelete = viewModel::deleteThread,
                        onEvent = { event ->
                            when (event) {
                                MessagesEvent.RequestRole -> onDefaultSms()
                                MessagesEvent.ClearSearch -> viewModel.closeSearch()
                                MessagesEvent.NewMessage ->
                                    nav.navigate("new-message?address=&body=")
                                is MessagesEvent.OpenThread -> {
                                    val address = state.threads
                                        .firstOrNull { it.threadId == event.threadId }
                                        ?.address
                                        .orEmpty()
                                    nav.navigate(
                                        "conversation/${event.threadId}" +
                                            "?address=${Uri.encode(address)}",
                                    )
                                }
                            }
                        },
                    )
                }
                composable(
                    route = "conversation/{threadId}?address={address}",
                    arguments = listOf(
                        navArgument("threadId") { type = NavType.LongType },
                        navArgument("address") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("body") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
                ) { backStack ->
                    val threadId = backStack.arguments?.getLong("threadId") ?: 0L
                    val address = backStack.arguments?.getString("address").orEmpty()
                    val draft = backStack.arguments?.getString("body").orEmpty()
                    val viewModel: ConversationViewModel = viewModel(
                        factory = ConversationViewModel.Factory(
                            threadId = threadId,
                            initialAddress = address,
                            initialDraft = draft,
                            context = context,
                            messaging = container.messaging,
                            contacts = container.contacts,
                            blockedSenders = container.blockedSenders,
                            threadSims = container.threadSims,
                            repository = container.repository,
                            sender = container.smsSender,
                            role = container.smsRole,
                            notifier = container.notifier,
                            appScope = container.appScope,
                        ),
                    )
                    val state by viewModel.state.collectAsStateWithLifecycle()
                    val now by produceState(System.currentTimeMillis()) {
                        while (true) {
                            value = System.currentTimeMillis()
                            delay(60_000)
                        }
                    }
                    LifecycleResumeEffect(Unit) {
                        viewModel.refresh()
                        onPauseOrDispose {}
                    }
                    ConversationScreen(
                        state = state,
                        now = now,
                        onBack = { nav.popBackStack() },
                        onCall = { target ->
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_DIAL,
                                    Uri.fromParts("tel", target, null),
                                ),
                            )
                        },
                        onDraft = viewModel::setDraft,
                        onSend = viewModel::send,
                        onRetry = viewModel::retry,
                        onLoadEarlier = viewModel::loadEarlier,
                        onSelectSub = viewModel::selectSub,
                        onCopyCode = onCopyCode,
                        onCopyMessage = { body -> context.copyMessage(body) },
                        onForward = { body ->
                            // Task 10's New message screen consumes this request.
                            container.composeRequest.value = ComposeRequest(
                                address = "",
                                body = body,
                            )
                        },
                        onDeleteMessage = viewModel::deleteMessage,
                        onBlock = viewModel::block,
                        onUnblock = viewModel::unblock,
                        onDeleteConversation = {
                            viewModel.deleteConversation()
                            nav.popBackStack()
                        },
                    )
                }
                composable(
                    route = "new-message?address={address}&body={body}",
                    arguments = listOf(
                        navArgument("address") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("body") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
                ) { backStack ->
                    val address = backStack.arguments?.getString("address").orEmpty()
                    val body = backStack.arguments?.getString("body").orEmpty()
                    val viewModel: NewMessageViewModel = viewModel(
                        factory = NewMessageViewModel.Factory(
                            initialAddress = address,
                            initialBody = body,
                            contacts = container.contacts,
                            messaging = container.messaging,
                            sender = container.smsSender,
                            role = container.smsRole,
                        ),
                    )
                    val ui by viewModel.state.collectAsStateWithLifecycle()
                    LifecycleResumeEffect(Unit) {
                        viewModel.refresh()
                        onPauseOrDispose {}
                    }
                    NewMessageScreen(
                        state = ui,
                        onBack = { nav.popBackStack() },
                        onTo = viewModel::setTo,
                        onPick = viewModel::pick,
                        onClearRecipient = viewModel::clearRecipient,
                        onBody = viewModel::setBody,
                        onSend = {
                            viewModel.send(
                                onSent = { threadId ->
                                    nav.navigate(
                                        "conversation/$threadId" +
                                            "?address=${Uri.encode(ui.to)}&body=",
                                    ) {
                                        popUpTo("new-message?address={address}&body={body}") {
                                            inclusive = true
                                        }
                                    }
                                },
                                onNeedsRole = onDefaultSms,
                            )
                        },
                        onRequestRole = onDefaultSms,
                    )
                }
                composable("guide") {
                    val fromSettings =
                        nav.previousBackStackEntry?.destination?.route == "settings"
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
            val tab = QuillTab.entries.firstOrNull { it.route == route }
            if (tab != null) {
                QuillBottomBar(
                    current = tab,
                    unread = unread > 0,
                    onSelect = { target ->
                        if (target.route != route) {
                            nav.navigate(target.route) {
                                popUpTo(QuillTab.HOME.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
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
