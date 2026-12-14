package com.benyamin.quill.ui.messages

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.R
import com.benyamin.quill.data.contacts.ContactSuggestion
import com.benyamin.quill.data.contacts.PhoneNumbers
import com.benyamin.quill.ui.components.ButtonShape
import com.benyamin.quill.ui.components.LabelStyle
import com.benyamin.quill.ui.theme.MonoFamily
import com.benyamin.quill.ui.theme.PersianFamily
import com.benyamin.quill.ui.theme.QuillColors

private val AvatarShape = RoundedCornerShape(8.dp)
private val FieldShape = RoundedCornerShape(8.dp)

const val NEW_MESSAGE_TO_TAG = "new-message-to"
const val NEW_MESSAGE_BODY_TAG = "new-message-body"
const val NEW_MESSAGE_SEND_TAG = "new-message-send"
const val NEW_MESSAGE_CONTACTS_TAG = "new-message-contacts"
const val NEW_MESSAGE_RECIPIENT_TAG = "new-message-recipient"
const val NEW_MESSAGE_CLEAR_TAG = "new-message-clear"

fun suggestionTag(number: String): String = "suggestion-${PhoneNumbers.normalize(number)}"

@Composable
fun NewMessageScreen(
    state: NewMessageUiState,
    onBack: () -> Unit,
    onTo: (String) -> Unit,
    onPick: (ContactSuggestion) -> Unit,
    onClearRecipient: () -> Unit,
    onBody: (String) -> Unit,
    onSend: () -> Unit,
    onRequestRole: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val toFocus = remember { FocusRequester() }
    val bodyFocus = remember { FocusRequester() }
    val canCompose = state.to.isNotBlank() && state.body.isNotBlank() && !state.sending
    val persian = state.body.any { it.code in 0x0600..0x06FF }
    val visible = remember(state.suggestions, state.to, state.selected) {
        if (state.selected == null) filterContacts(state.suggestions, state.to) else emptyList()
    }

    LaunchedEffect(Unit) {
        if (state.to.isBlank()) {
            toFocus.requestFocus()
        } else {
            bodyFocus.requestFocus()
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(QuillColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeaderAction(
                R.drawable.ic_chevron_left,
                "Back",
                onBack,
            )
            Text(
                "New message",
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                color = QuillColors.Text,
            )
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp),
        ) {
            Text("TO", Modifier.padding(top = 8.dp, bottom = 8.dp), style = LabelStyle)
            if (state.selected != null) {
                RecipientChip(
                    suggestion = state.selected,
                    onClear = onClearRecipient,
                    onBodyFocus = { bodyFocus.requestFocus() },
                )
            } else {
                ToField(
                    value = state.to,
                    onValueChange = onTo,
                    focusRequester = toFocus,
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when {
                    state.selected != null -> Unit
                    !state.contactsAvailable -> ContactsHint()
                    state.loading && visible.isEmpty() -> Unit
                    visible.isEmpty() && state.to.isNotBlank() -> Text(
                        "No matching contacts. Quill will send to the number you typed.",
                        modifier = Modifier.padding(top = 8.dp),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = QuillColors.Text2,
                    )

                    visible.isEmpty() -> Text(
                        "No contacts yet. Type a number to start a message.",
                        modifier = Modifier.padding(top = 8.dp),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = QuillColors.Text2,
                    )

                    else -> LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 8.dp),
                    ) {
                        items(visible, key = { it.number }) { suggestion ->
                            SuggestionRow(
                                suggestion = suggestion,
                                onClick = { onPick(suggestion) },
                            )
                        }
                    }
                }
            }
            Text(
                "MESSAGE",
                Modifier.padding(top = 8.dp, bottom = 8.dp),
                style = LabelStyle,
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp, max = 160.dp)
                    .clip(FieldShape)
                    .background(QuillColors.Surface1)
                    .border(1.dp, QuillColors.Line, FieldShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                BasicTextField(
                    value = state.body,
                    onValueChange = onBody,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(bodyFocus)
                        .testTag(NEW_MESSAGE_BODY_TAG)
                        .semantics { contentDescription = "Message" },
                    textStyle = TextStyle(
                        fontFamily = if (persian) PersianFamily else MonoFamily,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = QuillColors.Text,
                    ),
                    cursorBrush = SolidColor(QuillColors.Primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                    maxLines = 6,
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth()) {
                            if (state.body.isEmpty()) {
                                Text(
                                    "Message",
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    color = QuillColors.Text2,
                                )
                            }
                            inner()
                        }
                    },
                )
            }
            if (state.error != null) {
                Text(
                    state.error,
                    Modifier.padding(top = 6.dp),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = QuillColors.Loss,
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (state.readOnly) {
                    Text(
                        "Quill is not your default messaging app.",
                        modifier = Modifier.weight(1f),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = QuillColors.Text2,
                    )
                }
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(FieldShape)
                        .background(
                            if (canCompose) QuillColors.Primary else QuillColors.Surface3,
                        )
                        .clickable(
                            enabled = canCompose,
                            role = Role.Button,
                        ) {
                            if (state.readOnly) onRequestRole() else onSend()
                        }
                        .semantics {
                            contentDescription = "Send message"
                            if (!canCompose) disabled()
                        }
                        .testTag(NEW_MESSAGE_SEND_TAG),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_send),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = if (canCompose) QuillColors.OnPrimary else QuillColors.Text2,
                    )
                }
            }
        }
    }
}

@Composable
private fun ToField(
    value: String,
    onValueChange: (String) -> Unit,
    focusRequester: FocusRequester,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(FieldShape)
            .background(QuillColors.Surface1)
            .border(1.dp, QuillColors.Line, FieldShape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag(NEW_MESSAGE_TO_TAG)
                    .semantics { contentDescription = "Recipient" },
                textStyle = TextStyle(
                    fontFamily = MonoFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = QuillColors.Text,
                ),
                singleLine = true,
                cursorBrush = SolidColor(QuillColors.Primary),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth()) {
                        if (value.isEmpty()) {
                            Text(
                                "Name or number",
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = QuillColors.Text2,
                            )
                        }
                        inner()
                    }
                },
            )
        }
    }
}

@Composable
private fun RecipientChip(
    suggestion: ContactSuggestion,
    onClear: () -> Unit,
    onBodyFocus: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(FieldShape)
            .background(QuillColors.Surface1)
            .border(1.dp, QuillColors.Line, FieldShape)
            .clickable(role = Role.Button, onClick = onBodyFocus)
            .testTag(NEW_MESSAGE_RECIPIENT_TAG)
            .padding(start = 8.dp, end = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(QuillColors.Surface3),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                suggestion.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                fontFamily = if (suggestion.name.any { it.code in 0x0600..0x06FF }) {
                    PersianFamily
                } else {
                    null
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = QuillColors.Text2,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                suggestion.name,
                fontFamily = if (suggestion.name.any { it.code in 0x0600..0x06FF }) {
                    PersianFamily
                } else {
                    null
                },
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = QuillColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                suggestion.number,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = QuillColors.Text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier
                .size(40.dp)
                .clickable(role = Role.Button, onClick = onClear)
                .testTag(NEW_MESSAGE_CLEAR_TAG)
                .semantics { contentDescription = "Clear recipient" },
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

@Composable
private fun SuggestionRow(
    suggestion: ContactSuggestion,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(suggestionTag(suggestion.number)),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(AvatarShape)
                .background(QuillColors.Surface3)
                .border(1.dp, QuillColors.Line, AvatarShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                suggestion.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                fontFamily = if (suggestion.name.any { it.code in 0x0600..0x06FF }) {
                    PersianFamily
                } else {
                    null
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = QuillColors.Text2,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                suggestion.name,
                fontFamily = if (suggestion.name.any { it.code in 0x0600..0x06FF }) {
                    PersianFamily
                } else {
                    null
                },
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = QuillColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                suggestion.number,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = QuillColors.Text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ContactsHint() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .testTag(NEW_MESSAGE_CONTACTS_TAG),
    ) {
        Text("Contact suggestions need contacts access", style = LabelStyle)
        Spacer(Modifier.height(8.dp))
        Text(
            "Quill can still send to a number you type.",
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = QuillColors.TextBody,
        )
    }
}

@Composable
private fun HeaderAction(
    @DrawableRes icon: Int,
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

