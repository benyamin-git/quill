package com.benyamin.quill.ui.messages.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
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
import com.benyamin.quill.sms.SmsText
import com.benyamin.quill.ui.components.ButtonShape
import com.benyamin.quill.ui.messages.SimChoice
import com.benyamin.quill.ui.theme.MonoFamily
import com.benyamin.quill.ui.theme.PersianFamily
import com.benyamin.quill.ui.theme.QuillColors

const val COMPOSER_FIELD_TAG = "conversation-composer-field"
const val COMPOSER_SEND_TAG = "conversation-send"
const val COMPOSER_COUNTER_TAG = "conversation-counter"
const val COMPOSER_SIM_TAG = "conversation-sim-chip"

private val SendShape = RoundedCornerShape(8.dp)
private val ChipShape = RoundedCornerShape(6.dp)

@Composable
fun Composer(
    draft: String,
    sending: Boolean,
    readOnly: Boolean,
    blocked: Boolean,
    subs: List<SimChoice>,
    selectedSubId: Int?,
    onDraft: (String) -> Unit,
    onSend: () -> Unit,
    onPickSim: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val persian = draft.any { it.code in 0x0600..0x06FF }
    val canSend = draft.isNotBlank() && !sending && !readOnly && !blocked
    val counter = SmsText.counter(draft)

    Column(
        modifier
            .fillMaxWidth()
            .background(QuillColors.Background)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
    ) {
        if (subs.size > 1) {
            SimChip(
                label = subs.firstOrNull { it.subId == selectedSubId }?.label
                    ?: subs.first().label,
                onClick = onPickSim,
            )
            Spacer(Modifier.height(8.dp))
        }
        if (blocked) {
            Text(
                "You blocked this sender. Unblock them to send messages.",
                modifier = Modifier.padding(bottom = 8.dp),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = QuillColors.Text2,
            )
        } else if (readOnly) {
            Text(
                "Quill is not your default messaging app.",
                modifier = Modifier.padding(bottom = 8.dp),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = QuillColors.Text2,
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(ButtonShape)
                    .background(QuillColors.Surface1)
                    .border(1.dp, QuillColors.Line, ButtonShape)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                BasicTextField(
                    value = draft,
                    onValueChange = onDraft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(COMPOSER_FIELD_TAG)
                        .semantics { contentDescription = "Message" },
                    enabled = !readOnly && !blocked,
                    textStyle = TextStyle(
                        fontFamily = if (persian) PersianFamily else MonoFamily,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = QuillColors.Text,
                    ),
                    cursorBrush = SolidColor(QuillColors.Primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = { if (canSend) onSend() },
                    ),
                    maxLines = 5,
                    decorationBox = { inner ->
                        Box(Modifier.fillMaxWidth()) {
                            if (draft.isEmpty()) {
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
            Box(
                Modifier
                    .size(44.dp)
                    .clip(SendShape)
                    .background(
                        if (canSend) QuillColors.Primary else QuillColors.Surface3,
                    )
                    .clickable(enabled = canSend, role = Role.Button, onClick = onSend)
                    .semantics {
                        contentDescription = "Send message"
                        if (!canSend) disabled()
                    }
                    .testTag(COMPOSER_SEND_TAG),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_send),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (canSend) QuillColors.OnPrimary else QuillColors.Text2,
                )
            }
        }
        if (counter.show) {
            Text(
                "${counter.used}/${counter.limit} · ${counter.parts} parts",
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 4.dp)
                    .testTag(COMPOSER_COUNTER_TAG),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = if (counter.parts > 1) QuillColors.Warning else QuillColors.Text2,
            )
        }
    }
}

@Composable
private fun SimChip(label: String, onClick: () -> Unit) {
    val width = LocalConfiguration.current.screenWidthDp.dp
    Row(
        Modifier
            .widthIn(max = width * 0.7f)
            .height(24.dp)
            .clip(ChipShape)
            .border(1.dp, QuillColors.Line, ChipShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "Send from $label" }
            .testTag(COMPOSER_SIM_TAG)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_phone),
            contentDescription = null,
            modifier = Modifier.size(12.dp),
            tint = QuillColors.Text2,
        )
        Text(
            label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = QuillColors.Text2,
        )
    }
}
