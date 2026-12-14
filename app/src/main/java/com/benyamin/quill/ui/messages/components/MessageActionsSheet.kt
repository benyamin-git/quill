package com.benyamin.quill.ui.messages.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.R
import com.benyamin.quill.ui.components.LabelStyle
import com.benyamin.quill.ui.theme.PersianFamily
import com.benyamin.quill.ui.theme.QuillColors

const val MESSAGE_ACTION_COPY = "message-action-copy"
const val MESSAGE_ACTION_FORWARD = "message-action-forward"
const val MESSAGE_ACTION_DELETE = "message-action-delete"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageActionsSheet(
    body: String,
    onCopy: () -> Unit,
    onForward: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        containerColor = QuillColors.Surface1,
        contentColor = QuillColors.Text,
        scrimColor = Color.Black.copy(alpha = 0.64f),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(QuillColors.Gesture),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text("MESSAGE", style = LabelStyle)
            Spacer(Modifier.height(4.dp))
            Text(
                body,
                fontFamily = if (body.any { it.code in 0x0600..0x06FF }) PersianFamily else null,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = QuillColors.TextBody,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            SheetRow(R.drawable.ic_copy, "Copy text", MESSAGE_ACTION_COPY, onClick = onCopy)
            SheetRow(R.drawable.ic_send, "Forward", MESSAGE_ACTION_FORWARD, onClick = onForward)
            SheetRow(
                R.drawable.ic_trash,
                "Delete message",
                MESSAGE_ACTION_DELETE,
                tint = QuillColors.Loss,
                onClick = onDelete,
            )
        }
    }
}

@Composable
internal fun SheetRow(
    @DrawableRes icon: Int,
    label: String,
    tag: String,
    tint: Color = QuillColors.Text,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = tint,
        )
        Text(
            label,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = tint,
        )
    }
}
