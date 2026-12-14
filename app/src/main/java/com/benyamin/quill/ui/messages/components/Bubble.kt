package com.benyamin.quill.ui.messages.components

import android.provider.Telephony
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.R
import com.benyamin.quill.data.messaging.MessageRow
import com.benyamin.quill.sms.CodeParser
import com.benyamin.quill.ui.format.clockTime
import com.benyamin.quill.ui.theme.MonoFamily
import com.benyamin.quill.ui.theme.PersianFamily
import com.benyamin.quill.ui.theme.QuillColors
import java.time.ZoneId
import kotlinx.coroutines.delay

private val IncomingShape = RoundedCornerShape(4.dp, 12.dp, 12.dp, 12.dp)
private val OutgoingShape = RoundedCornerShape(12.dp, 12.dp, 4.dp, 12.dp)
private val ChipShape = RoundedCornerShape(6.dp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Bubble(
    message: MessageRow,
    maxWidth: Dp,
    retryEnabled: Boolean,
    onCopyCode: (String) -> Unit,
    onRetry: (MessageRow) -> Unit,
    onLongPress: (MessageRow) -> Unit,
    modifier: Modifier = Modifier,
) {
    val outgoing = message.type != Telephony.Sms.MESSAGE_TYPE_INBOX
    val failed = message.type == Telephony.Sms.MESSAGE_TYPE_FAILED
    val parsed = if (outgoing) null else remember(message.body) { CodeParser.parse(message.body) }
    val persian = message.body.any { it.code in 0x0600..0x06FF }

    val background = when {
        failed -> Color.Transparent
        outgoing -> QuillColors.Primary
        else -> QuillColors.Surface3
    }
    val textColor = if (outgoing && !failed) QuillColors.OnPrimary else QuillColors.Text
    val metaColor = when {
        failed -> QuillColors.Loss
        outgoing -> QuillColors.OnPrimary
        else -> QuillColors.Text2
    }
    val shape = if (outgoing) OutgoingShape else IncomingShape
    val canRetry = failed && retryEnabled
    val retryHint = if (canRetry) {
        Modifier.semantics { contentDescription = "Retry message" }
    } else {
        Modifier
    }

    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = if (outgoing) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            Modifier
                .widthIn(max = maxWidth)
                .clip(shape)
                .background(background)
                .border(
                    width = 1.dp,
                    color = when {
                        failed -> QuillColors.Loss
                        outgoing -> Color.Transparent
                        else -> QuillColors.LineSoft
                    },
                    shape = shape,
                )
                .combinedClickable(
                    role = Role.Button,
                    onClick = { if (canRetry) onRetry(message) },
                    onLongClick = { onLongPress(message) },
                )
                .then(retryHint)
                .testTag(bubbleTag(message.id))
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                message.body,
                style = TextStyle(
                    fontFamily = if (persian) PersianFamily else MonoFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = textColor,
                    textDirection = if (persian) TextDirection.Rtl else TextDirection.Ltr,
                ),
            )
            if (parsed != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    parsed.code,
                    fontSize = 32.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.64).sp,
                    color = QuillColors.Primary,
                )
                Spacer(Modifier.height(4.dp))
                CopyCodeChip(parsed.code, onCopyCode)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                meta(message, outgoing, failed, retryEnabled),
                modifier = Modifier.align(Alignment.End),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.End,
                color = metaColor,
            )
        }
    }
}

@Composable
private fun CopyCodeChip(code: String, onCopyCode: (String) -> Unit) {
    var copied by remember(code) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }
    Row(
        Modifier
            .height(32.dp)
            .clip(ChipShape)
            .border(1.dp, QuillColors.PrimaryLine, ChipShape)
            .clickable(role = Role.Button) {
                onCopyCode(code)
                copied = true
            }
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_copy),
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = QuillColors.Primary,
        )
        Text(
            if (copied) "Copied" else "Copy code",
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = QuillColors.Primary,
        )
    }
}

private fun meta(
    message: MessageRow,
    outgoing: Boolean,
    failed: Boolean,
    retryEnabled: Boolean,
): String {
    val time = clockTime(message.date, ZoneId.systemDefault())
    if (!outgoing) return time
    if (failed) return if (retryEnabled) "$time · Not sent · Tap to retry" else "$time · Not sent"
    val status = when (message.type) {
        Telephony.Sms.MESSAGE_TYPE_OUTBOX,
        Telephony.Sms.MESSAGE_TYPE_QUEUED,
        -> "Sending"

        else -> "Sent"
    }
    return "$time · $status"
}

fun bubbleTag(messageId: Long): String = "bubble-$messageId"
