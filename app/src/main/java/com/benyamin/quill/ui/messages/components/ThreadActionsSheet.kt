package com.benyamin.quill.ui.messages.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.benyamin.quill.R
import com.benyamin.quill.ui.components.LabelStyle
import com.benyamin.quill.ui.theme.QuillColors

const val THREAD_ACTION_CALL = "thread-action-call"
const val THREAD_ACTION_ADD_CONTACT = "thread-action-add-contact"
const val THREAD_ACTION_BLOCK = "thread-action-block"
const val THREAD_ACTION_UNBLOCK = "thread-action-unblock"
const val THREAD_ACTION_DELETE = "thread-action-delete"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThreadActionsSheet(
    title: String,
    blocked: Boolean,
    addToContacts: Boolean,
    onCall: () -> Unit,
    onAddContact: () -> Unit,
    onBlock: () -> Unit,
    onUnblock: () -> Unit,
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
            Text(title, style = LabelStyle)
            Spacer(Modifier.height(12.dp))
            if (addToContacts) {
                SheetRow(
                    R.drawable.ic_user,
                    "Add to contacts",
                    THREAD_ACTION_ADD_CONTACT,
                    onClick = onAddContact,
                )
            }
            if (blocked) {
                SheetRow(
                    R.drawable.ic_bell_off,
                    "Unblock sender",
                    THREAD_ACTION_UNBLOCK,
                    tint = QuillColors.Primary,
                    onClick = onUnblock,
                )
            } else {
                SheetRow(R.drawable.ic_phone, "Call", THREAD_ACTION_CALL, onClick = onCall)
                SheetRow(
                    R.drawable.ic_block,
                    "Block sender",
                    THREAD_ACTION_BLOCK,
                    tint = QuillColors.Loss,
                    onClick = onBlock,
                )
            }
            SheetRow(
                R.drawable.ic_trash,
                "Delete conversation",
                THREAD_ACTION_DELETE,
                tint = QuillColors.Loss,
                onClick = onDelete,
            )
        }
    }
}
