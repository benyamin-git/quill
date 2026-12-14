package com.benyamin.quill.ui.messages.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.benyamin.quill.ui.theme.QuillColors

const val DELETE_CONFIRM_TAG = "delete-confirm"
const val DELETE_CANCEL_TAG = "delete-cancel"

@Composable
fun DeleteDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = QuillColors.Surface2,
        titleContentColor = QuillColors.Text,
        textContentColor = QuillColors.Text2,
        title = { Text("Delete conversation?") },
        text = {
            Text(
                "This removes every message in this conversation from this phone. " +
                    "Blocked senders stay blocked.",
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(DELETE_CONFIRM_TAG)) {
                Text("Delete", color = QuillColors.Loss)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag(DELETE_CANCEL_TAG)) {
                Text("Cancel", color = QuillColors.Text2)
            }
        },
    )
}
