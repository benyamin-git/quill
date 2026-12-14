package com.benyamin.quill.ui.messages.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.R
import com.benyamin.quill.data.messaging.ThreadKind
import com.benyamin.quill.data.messaging.ThreadSummary
import com.benyamin.quill.ui.format.relativeTime
import com.benyamin.quill.ui.theme.PersianFamily
import com.benyamin.quill.ui.theme.QuillColors
import java.time.ZoneId

private val AvatarShape = RoundedCornerShape(8.dp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ThreadRow(
    thread: ThreadSummary,
    now: Long,
    onClick: () -> Unit,
    onBlock: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onUnblock: (() -> Unit)? = null,
    selecting: Boolean = false,
    selected: Boolean = false,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val title = thread.displayName?.takeIf { it.isNotBlank() } ?: thread.address
    val titleFont = persianFamily(title)
    val snippetFont = persianFamily(thread.snippet)
    val initial = initialOf(thread)
    val titleColor = if (selected) QuillColors.OnPrimary else QuillColors.Text
    val metaColor = if (selected) QuillColors.OnPrimary else QuillColors.Text2
    val snippetColor = when {
        selected -> QuillColors.OnPrimary.copy(alpha = 0.88f)
        thread.unread -> QuillColors.TextBody
        else -> QuillColors.Text2
    }

    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .background(if (selected) QuillColors.Primary else Color.Transparent)
                .combinedClickable(
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = onLongPress,
                )
                .then(
                    if (selecting) {
                        Modifier.semantics { this.selected = selected }
                    } else {
                        Modifier
                    },
                )
                .testTag(threadTag(thread.threadId))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                Modifier
                    .size(36.dp)
                    .clip(AvatarShape)
                    .background(
                        if (selected) {
                            QuillColors.OnPrimary.copy(alpha = 0.16f)
                        } else {
                            QuillColors.Surface3
                        },
                    )
                    .border(
                        1.dp,
                        if (selected) {
                            QuillColors.OnPrimary.copy(alpha = 0.42f)
                        } else {
                            QuillColors.Line
                        },
                        AvatarShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    selected -> Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = QuillColors.OnPrimary,
                    )
                    thread.blocked -> Icon(
                        painter = painterResource(R.drawable.ic_block),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = QuillColors.Text2,
                    )
                    else -> Text(
                        initial,
                        fontFamily = persianFamily(initial),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QuillColors.Text2,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        title,
                        modifier = Modifier.weight(1f),
                        fontFamily = titleFont,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = if (thread.unread) FontWeight.Bold else FontWeight.SemiBold,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (thread.blocked) {
                            Icon(
                                painter = painterResource(R.drawable.ic_bell_off),
                                contentDescription = "Muted",
                                modifier = Modifier.size(14.dp),
                                tint = metaColor,
                            )
                        }
                        Text(
                            relativeTime(now, thread.date, ZoneId.systemDefault()),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = metaColor,
                        )
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        thread.snippet,
                        modifier = Modifier.weight(1f),
                        fontFamily = snippetFont,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = snippetColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (thread.unread) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) QuillColors.OnPrimary else QuillColors.Primary,
                                )
                                .semantics { contentDescription = "Unread" }
                                .testTag(unreadDotTag(thread.threadId)),
                        )
                    }
                }
            }
        }
        when {
            selecting -> Unit
            thread.blocked && onUnblock != null -> Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 60.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MiniAction(
                    icon = null,
                    label = "Unblock",
                    tag = unblockThreadTag(thread.threadId),
                    onClick = onUnblock,
                )
            }

            !thread.blocked && thread.kind == ThreadKind.UNKNOWN &&
                (onBlock != null || onDelete != null) -> Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 60.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onBlock != null) {
                    MiniAction(
                        icon = R.drawable.ic_block,
                        label = "Block",
                        tag = blockThreadTag(thread.threadId),
                        onClick = onBlock,
                    )
                }
                if (onDelete != null) {
                    MiniAction(
                        icon = R.drawable.ic_trash,
                        label = "Delete",
                        tag = deleteThreadTag(thread.threadId),
                        danger = true,
                        onClick = onDelete,
                    )
                }
            }
        }
        HorizontalDivider(
            color = if (selected) QuillColors.Primary else QuillColors.LineSoft,
        )
    }
}

@Composable
private fun MiniAction(
    @DrawableRes icon: Int?,
    label: String,
    tag: String,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val color = if (danger) QuillColors.Loss else QuillColors.TextBody
    Row(
        Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, QuillColors.Line, RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = color,
            )
        }
        Text(
            label,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = color,
        )
    }
}

fun unreadDotTag(threadId: Long): String = "thread-unread-$threadId"

fun blockThreadTag(threadId: Long): String = "thread-block-$threadId"

fun deleteThreadTag(threadId: Long): String = "thread-delete-$threadId"

fun unblockThreadTag(threadId: Long): String = "thread-unblock-$threadId"

fun threadTag(threadId: Long): String = "thread-$threadId"

private fun initialOf(thread: ThreadSummary): String {
    val name = thread.displayName?.trim().orEmpty()
    if (name.isNotEmpty()) return name.first().uppercaseChar().toString()
    if (thread.kind == ThreadKind.UNKNOWN) return "?"
    return thread.address.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
}

private fun persianFamily(text: String): FontFamily? =
    if (text.any { it.code in 0x0600..0x06FF }) PersianFamily else null
