package com.benyamin.quill.ui.messages

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.R
import com.benyamin.quill.data.messaging.ThreadFilter
import com.benyamin.quill.data.messaging.ThreadKind
import com.benyamin.quill.data.messaging.ThreadSummary
import com.benyamin.quill.ui.components.ButtonShape
import com.benyamin.quill.ui.components.CardShape
import com.benyamin.quill.ui.components.LabelStyle
import com.benyamin.quill.ui.messages.components.DeleteDialog
import com.benyamin.quill.ui.messages.components.FilterChips
import com.benyamin.quill.ui.messages.components.ThreadRow
import com.benyamin.quill.ui.theme.MonoFamily
import com.benyamin.quill.ui.theme.QuillColors

private val FabShape = RoundedCornerShape(16.dp)

@Composable
fun MessagesScreen(
    state: MessagesUiState,
    readOnly: Boolean,
    onFilter: (ThreadFilter) -> Unit,
    onSearch: () -> Unit,
    onQuery: (String) -> Unit,
    onCloseSearch: () -> Unit,
    onEvent: (MessagesEvent) -> Unit,
    onBlock: (ThreadSummary) -> Unit = {},
    onUnblock: (ThreadSummary) -> Unit = {},
    onDelete: (ThreadSummary) -> Unit = {},
    onMarkAllRead: () -> Unit = {},
    onEnterSelection: (Long?) -> Unit = {},
    onToggleSelection: (Long) -> Unit = {},
    onSelectAll: () -> Unit = {},
    onExitSelection: () -> Unit = {},
    onMarkSelectedRead: () -> Unit = {},
    onMarkSelectedUnread: () -> Unit = {},
    onBlockSelected: () -> Unit = {},
    onDeleteSelected: () -> Unit = {},
    modifier: Modifier = Modifier,
    now: Long = System.currentTimeMillis(),
) {
    var pendingDelete by remember { mutableStateOf<ThreadSummary?>(null) }
    var pendingMultiDelete by remember { mutableStateOf(false) }
    val selectedThreads = state.threads.filter { it.threadId in state.selected }
    val allVisibleSelected = state.threads.isNotEmpty() &&
        state.threads.all { it.threadId in state.selected }
    val canBlockSelected = selectedThreads.isNotEmpty() &&
        selectedThreads.all { it.kind == ThreadKind.UNKNOWN && !it.blocked }

    BackHandler(enabled = state.selecting) { onExitSelection() }
    DisposableEffect(Unit) {
        onDispose { onExitSelection() }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(QuillColors.Background),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            when {
                state.selecting -> SelectionBar(
                    selectedCount = state.selected.size,
                    allVisibleSelected = allVisibleSelected,
                    showBlock = canBlockSelected,
                    onClose = onExitSelection,
                    onSelectAll = onSelectAll,
                    onMarkRead = onMarkSelectedRead,
                    onMarkUnread = onMarkSelectedUnread,
                    onBlock = onBlockSelected,
                    onDelete = { pendingMultiDelete = true },
                )
                state.searching -> SearchBar(
                    query = state.query,
                    onQuery = onQuery,
                    onClose = onCloseSearch,
                )
                else -> {
                    TopBar(
                        onSearch = onSearch,
                        onMarkAllRead = onMarkAllRead,
                        onEnterSelection = { onEnterSelection(null) },
                    )
                    FilterChips(
                        selected = state.filter,
                        counts = state.counts,
                        onSelect = onFilter,
                    )
                    val helper = when (state.filter) {
                        ThreadFilter.UNKNOWN -> "Messages from senders who are not in your contacts."
                        ThreadFilter.BLOCKED -> "Blocked senders never notify and stay out of All."
                        else -> null
                    }
                    if (helper != null) {
                        Text(
                            helper,
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                bottom = 8.dp,
                            ),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = QuillColors.Text2,
                        )
                    }
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when {
                    state.loading && state.threads.isEmpty() -> Loading()
                    state.threads.isEmpty() -> EmptyState(
                        query = state.query,
                        onStart = {
                            onEvent(if (readOnly) MessagesEvent.RequestRole else MessagesEvent.NewMessage)
                        },
                        onClearSearch = { onEvent(MessagesEvent.ClearSearch) },
                    )
                    else -> LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 88.dp),
                    ) {
                        items(state.threads, key = { it.threadId }) { thread ->
                            ThreadRow(
                                thread = thread,
                                now = now,
                                onClick = {
                                    if (state.selecting) {
                                        onToggleSelection(thread.threadId)
                                    } else {
                                        onEvent(MessagesEvent.OpenThread(thread.threadId))
                                    }
                                },
                                onBlock = { onBlock(thread) },
                                onDelete = { pendingDelete = thread },
                                onUnblock = { onUnblock(thread) },
                                selecting = state.selecting,
                                selected = thread.threadId in state.selected,
                                onLongPress = { onEnterSelection(thread.threadId) },
                            )
                        }
                    }
                }
            }
        }
        if (!state.selecting) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .size(56.dp)
                    .clip(FabShape)
                    .background(QuillColors.Primary)
                    .clickable(role = Role.Button) {
                        onEvent(if (readOnly) MessagesEvent.RequestRole else MessagesEvent.NewMessage)
                    }
                    .semantics { contentDescription = "New message" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = QuillColors.OnPrimary,
                )
            }
        }
    }
    pendingDelete?.let { thread ->
        DeleteDialog(
            onConfirm = {
                pendingDelete = null
                onDelete(thread)
            },
            onDismiss = { pendingDelete = null },
        )
    }
    if (pendingMultiDelete) {
        DeleteDialog(
            count = state.selected.size,
            onConfirm = {
                pendingMultiDelete = false
                onDeleteSelected()
            },
            onDismiss = { pendingMultiDelete = false },
        )
    }
}

@Composable
private fun TopBar(
    onSearch: () -> Unit,
    onMarkAllRead: () -> Unit,
    onEnterSelection: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "Messages",
            modifier = Modifier.weight(1f),
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
            color = QuillColors.Text,
        )
        IconAction(R.drawable.ic_search, "Search messages", onSearch)
        Box {
            IconAction(
                icon = R.drawable.ic_more,
                description = "More options",
                onClick = { menuOpen = true },
            )
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                shape = CardShape,
                containerColor = QuillColors.Surface3,
            ) {
                MenuRow(
                    icon = R.drawable.ic_mark_read,
                    label = "Mark all as read",
                    onClick = {
                        menuOpen = false
                        onMarkAllRead()
                    },
                )
                HorizontalDivider(color = QuillColors.LineSoft)
                MenuRow(
                    icon = R.drawable.ic_check_all,
                    label = "Select conversations",
                    onClick = {
                        menuOpen = false
                        onEnterSelection()
                    },
                )
            }
        }
    }
}

@Composable
private fun MenuRow(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .width(232.dp)
            .height(48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = QuillColors.Text,
        )
        Text(
            label,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            color = QuillColors.Text,
        )
    }
}

@Composable
private fun SelectionBar(
    selectedCount: Int,
    allVisibleSelected: Boolean,
    showBlock: Boolean,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onMarkRead: () -> Unit,
    onMarkUnread: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit,
) {
    val hasSelection = selectedCount > 0
    Column(
        Modifier
            .fillMaxWidth()
            .background(QuillColors.Surface1),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(R.drawable.ic_close, "Close selection", onClose)
            Text(
                "$selectedCount selected",
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp),
                fontSize = 16.sp,
                lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold,
                color = QuillColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconAction(
                icon = R.drawable.ic_check_all,
                description = if (allVisibleSelected) "Deselect all" else "Select all",
                onClick = onSelectAll,
                tint = if (allVisibleSelected) QuillColors.Primary else QuillColors.Text2,
            )
            IconAction(
                icon = R.drawable.ic_mark_read,
                description = "Mark read",
                onClick = onMarkRead,
                enabled = hasSelection,
            )
            IconAction(
                icon = R.drawable.ic_mark_unread,
                description = "Mark unread",
                onClick = onMarkUnread,
                enabled = hasSelection,
            )
            if (showBlock) {
                IconAction(
                    icon = R.drawable.ic_block,
                    description = "Block",
                    onClick = onBlock,
                    tint = QuillColors.Loss,
                )
            }
            IconAction(
                icon = R.drawable.ic_trash,
                description = "Delete",
                onClick = onDelete,
                enabled = hasSelection,
                tint = QuillColors.Loss,
            )
        }
        HorizontalDivider(color = QuillColors.LineSoft)
    }
}

@Composable
private fun IconAction(
    @DrawableRes icon: Int,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color = QuillColors.Text2,
) {
    Box(
        Modifier
            .size(48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (enabled) tint else tint.copy(alpha = 0.38f),
        )
    }
}

@Composable
private fun SearchBar(query: String, onQuery: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(R.drawable.ic_chevron_left, "Close search", onClose)
        Row(
            Modifier
                .weight(1f)
                .height(40.dp)
                .clip(ButtonShape)
                .background(QuillColors.Surface1)
                .border(1.dp, QuillColors.Line, ButtonShape)
                .padding(start = 12.dp, end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = QuillColors.Text2,
            )
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus)
                    .testTag(SEARCH_FIELD_TAG),
                textStyle = TextStyle(
                    fontFamily = MonoFamily,
                    fontSize = 14.sp,
                    color = QuillColors.Text,
                ),
                singleLine = true,
                cursorBrush = SolidColor(QuillColors.Primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth()) {
                        if (query.isEmpty()) {
                            Text(
                                "Search messages",
                                fontSize = 14.sp,
                                color = QuillColors.Text2,
                            )
                        }
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clickable(role = Role.Button) { onQuery("") }
                        .semantics { contentDescription = "Clear search" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = QuillColors.Text2,
                    )
                }
            }
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Loading…", fontSize = 12.sp, color = QuillColors.Text2)
    }
}

@Composable
private fun EmptyState(
    query: String,
    onStart: () -> Unit,
    onClearSearch: () -> Unit,
) {
    val searching = query.isNotBlank()
    Column(
        Modifier
            .fillMaxSize()
            .padding(start = 32.dp, end = 32.dp, bottom = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (!searching) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(ButtonShape)
                    .background(QuillColors.Surface1)
                    .border(1.dp, QuillColors.Line, ButtonShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_message),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = QuillColors.Text2,
                )
            }
            Spacer(Modifier.height(16.dp))
        }
        Text(
            if (searching) "No results" else "No messages",
            style = LabelStyle,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (searching) {
                "Nothing matches «${query.trim()}». Try a name, number, or a word from the message."
            } else {
                "Messages you send and receive will appear here."
            },
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = QuillColors.TextBody,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .clip(ButtonShape)
                .clickable(role = Role.Button, onClick = if (searching) onClearSearch else onStart)
                .padding(12.dp),
        ) {
            Text(
                if (searching) "Clear search" else "Start a message",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = QuillColors.Primary,
            )
        }
    }
}

const val SEARCH_FIELD_TAG = "messages-search-field"
