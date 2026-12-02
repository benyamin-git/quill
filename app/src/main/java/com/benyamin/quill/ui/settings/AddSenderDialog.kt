package com.benyamin.quill.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.ui.theme.QuillColors
import kotlinx.coroutines.launch

@Composable
fun AddSenderDialog(
    senderAddresses: List<String>,
    onAdd: suspend (label: String, address: String) -> Boolean,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val canSubmit = name.isNotBlank() && address.isNotBlank() && !saving

    fun submit() {
        val cleanAddress = address.trim()
        if (senderAddresses.any { it.equals(cleanAddress, ignoreCase = true) }) {
            error = "Sender already added"
            return
        }
        scope.launch {
            saving = true
            val added = onAdd(name.trim(), cleanAddress)
            saving = false
            if (added) {
                onDismiss()
            } else {
                error = "Sender already added"
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        containerColor = QuillColors.Surface2,
        titleContentColor = QuillColors.Text,
        textContentColor = QuillColors.Text2,
        title = {
            Text("Add sender", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bank-name"),
                    label = { Text("Bank name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                    ),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = {
                        address = it
                        error = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .testTag("sender-id"),
                    label = { Text("Sender ID") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { message ->
                        { Text(message, color = QuillColors.Loss) }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(enabled = canSubmit, onClick = ::submit) {
                Text(
                    "Add",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (canSubmit) QuillColors.Primary else QuillColors.Outline,
                )
            }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) {
                Text("Cancel", fontSize = 14.sp, color = QuillColors.Text2)
            }
        },
    )
}
