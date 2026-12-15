package com.benyamin.quill.ui.messages

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.R
import com.benyamin.quill.data.contacts.PhoneNumbers
import com.benyamin.quill.data.messaging.MessageRow
import com.benyamin.quill.ui.components.LabelStyle
import com.benyamin.quill.ui.format.groupMessagesByDay
import com.benyamin.quill.ui.messages.components.Bubble
import com.benyamin.quill.ui.messages.components.Composer
import com.benyamin.quill.ui.messages.components.DeleteDialog
import com.benyamin.quill.ui.messages.components.MessageActionsSheet
import com.benyamin.quill.ui.messages.components.SimPickerSheet
import com.benyamin.quill.ui.messages.components.ThreadActionsSheet
import com.benyamin.quill.ui.theme.PersianFamily
import com.benyamin.quill.ui.theme.QuillColors
import java.time.ZoneId

private val AvatarShape = RoundedCornerShape(8.dp)
private val ButtonShape = RoundedCornerShape(8.dp)

const val CONVERSATION_LIST_TAG = "conversation-list"
const val CONVERSATION_EMPTY_TAG = "conversation-empty"
const val LOAD_EARLIER_TAG = "conversation-load-earlier"

@Composable
fun ConversationScreen(
    state: ConversationUiState,
    now: Long,
    onBack: () -> Unit,
    onCall: (String) -> Unit,
    onAddContact: (String) -> Unit = {},
    onDraft: (String) -> Unit,
    onSend: () -> Unit,
    onRetry: (MessageRow) -> Unit,
    onLoadEarlier: () -> Unit,
    onSelectSub: (Int) -> Unit,
    onCopyCode: (String) -> Unit,
    onCopyMessage: (String) -> Unit = {},
    onForward: (String) -> Unit = {},
    onDeleteMessage: (MessageRow) -> Unit = {},
    onBlock: () -> Unit = {},
    onUnblock: () -> Unit = {},
    onDeleteConversation: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var pickingSim by rememberSaveable { mutableStateOf(false) }
    var actionMessage by remember { mutableStateOf<MessageRow?>(null) }
    var threadSheet by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val groups = remember(state.messages, now) {
        groupMessagesByDay(state.messages, now, ZoneId.systemDefault())
    }
    val listState = rememberLazyListState()
    val newest = state.messages.maxOfOrNull { it.id }

    LaunchedEffect(newest) {
        if (newest != null) {
            val last = state.messages.size + groups.size +
                (if (state.canLoadEarlier) 1 else 0) - 1
            if (last >= 0) listState.scrollToItem(last)
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(QuillColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Header(
            title = state.title.ifBlank { state.address.ifBlank { "Messages" } },
            address = state.address,
            blocked = state.blocked,
            onBack = onBack,
            onCall = onCall,
            onMore = { threadSheet = true },
        )
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            when {
                state.loading && state.messages.isEmpty() -> Loading()
                state.messages.isEmpty() -> EmptyConversation()
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(CONVERSATION_LIST_TAG),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.canLoadEarlier) {
                        item(key = "earlier") {
                            LoadEarlier(onLoadEarlier)
                        }
                    }
                    groups.forEach { group ->
                        item(key = "day-${group.label}") {
                            DayHeader(group.label)
                        }
                        items(group.messages, key = { it.id }) { message ->
                            Bubble(
                                message = message,
                                maxWidth = bubbleWidth(),
                                retryEnabled = !state.readOnly && !state.blocked,
                                onCopyCode = onCopyCode,
                                onRetry = onRetry,
                                onLongPress = { actionMessage = it },
                            )
                        }
                    }
                }
            }
        }
        Composer(
            draft = state.draft,
            sending = state.sending,
            readOnly = state.readOnly,
            blocked = state.blocked,
            subs = state.subs,
            selectedSubId = state.selectedSubId,
            onDraft = onDraft,
            onSend = onSend,
            onPickSim = { pickingSim = true },
        )
    }

    if (pickingSim) {
        SimPickerSheet(
            choices = state.subs,
            selectedSubId = state.selectedSubId,
            onSelect = { subId ->
                pickingSim = false
                onSelectSub(subId)
            },
            onDismiss = { pickingSim = false },
        )
    }

    actionMessage?.let { message ->
        MessageActionsSheet(
            body = message.body,
            onCopy = {
                actionMessage = null
                onCopyMessage(message.body)
            },
            onForward = {
                actionMessage = null
                onForward(message.body)
            },
            onDelete = {
                actionMessage = null
                onDeleteMessage(message)
            },
            onDismiss = { actionMessage = null },
        )
    }

    if (threadSheet) {
        ThreadActionsSheet(
            title = state.title.ifBlank { state.address },
            blocked = state.blocked,
            addToContacts = !state.isContact && PhoneNumbers.lookupKey(state.address) != null,
            onCall = {
                threadSheet = false
                onCall(state.address)
            },
            onAddContact = {
                threadSheet = false
                onAddContact(state.address)
            },
            onBlock = {
                threadSheet = false
                onBlock()
            },
            onUnblock = {
                threadSheet = false
                onUnblock()
            },
            onDelete = {
                threadSheet = false
                confirmDelete = true
            },
            onDismiss = { threadSheet = false },
        )
    }

    if (confirmDelete) {
        DeleteDialog(
            onConfirm = {
                confirmDelete = false
                onDeleteConversation()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun Header(
    title: String,
    address: String,
    blocked: Boolean,
    onBack: () -> Unit,
    onCall: (String) -> Unit,
    onMore: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconAction(R.drawable.ic_chevron_left, "Back", onBack)
        Box(
            Modifier
                .size(32.dp)
                .clip(AvatarShape)
                .background(QuillColors.Surface3),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                initial(title, address),
                fontFamily = if (title.any { it.code in 0x0600..0x06FF }) PersianFamily else null,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = QuillColors.Text2,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontFamily = if (title.any { it.code in 0x0600..0x06FF }) PersianFamily else null,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = QuillColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "SMS",
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = QuillColors.Text2,
            )
        }
        if (!blocked) {
            IconAction(R.drawable.ic_phone, "Call $title") { onCall(address) }
        }
        IconAction(R.drawable.ic_more, "Conversation options", onMore)
    }
}

@Composable
private fun IconAction(
    @androidx.annotation.DrawableRes icon: Int,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(40.dp)
            .clip(ButtonShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = QuillColors.Text2,
        )
    }
}

@Composable
private fun DayHeader(label: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = LabelStyle)
    }
}

@Composable
private fun LoadEarlier(onLoadEarlier: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "Load earlier messages",
            modifier = Modifier
                .clip(ButtonShape)
                .clickable(role = Role.Button, onClick = onLoadEarlier)
                .testTag(LOAD_EARLIER_TAG)
                .padding(8.dp),
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = QuillColors.Primary,
        )
    }
}

@Composable
private fun Loading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Loading…", fontSize = 12.sp, color = QuillColors.Text2)
    }
}

@Composable
private fun EmptyConversation() {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp)
            .testTag(CONVERSATION_EMPTY_TAG),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("No messages yet", style = LabelStyle)
        Spacer(Modifier.height(8.dp))
        Text(
            "Send the first message below.",
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = QuillColors.TextBody,
        )
    }
}

@Composable
private fun bubbleWidth() = (LocalConfiguration.current.screenWidthDp * 0.82f).dp

private fun initial(title: String, address: String): String {
    val word = title.trim()
    if (word.isNotEmpty() && word != address.trim()) {
        return word.first().uppercaseChar().toString()
    }
    return when {
        address.isBlank() -> "?"
        address.any { it.isLetter() } -> address.trim().first().uppercaseChar().toString()
        else -> "#"
    }
}
