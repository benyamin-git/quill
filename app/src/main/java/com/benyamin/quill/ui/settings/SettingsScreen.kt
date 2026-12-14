package com.benyamin.quill.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.BuildConfig
import com.benyamin.quill.R
import com.benyamin.quill.data.model.Sender
import com.benyamin.quill.permissions.PermissionStatus
import com.benyamin.quill.ui.components.ButtonShape
import com.benyamin.quill.ui.components.CardShape
import com.benyamin.quill.ui.components.LabelStyle
import com.benyamin.quill.ui.theme.QuillColors

@Composable
fun SettingsScreen(
    senders: List<Sender>,
    status: PermissionStatus,
    codeNotifications: Boolean,
    balanceNotifications: Boolean,
    messageNotifications: Boolean,
    balanceCount: Int,
    messageCount: Int,
    onBack: () -> Unit,
    onAddSender: suspend (label: String, address: String) -> Boolean,
    onRemoveSender: (Long) -> Unit,
    onToggleCodes: (Boolean) -> Unit,
    onToggleBalance: (Boolean) -> Unit,
    onToggleMessages: (Boolean) -> Unit,
    onOpenGuide: () -> Unit,
    onClearHistory: () -> Unit,
    onDefaultSms: () -> Unit,
) {
    var showAddSender by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(QuillColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        SettingsHeader(onBack)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            Text("MESSAGING", Modifier.padding(top = 20.dp, bottom = 8.dp), style = LabelStyle)
            SettingsGroup {
                ActionRow(
                    title = "Default SMS app",
                    subtitle = if (status.defaultSms) {
                        "Quill is the default"
                    } else {
                        "Tap to set Quill as default"
                    },
                    value = if (status.defaultSms) "Active" else null,
                    onClick = onDefaultSms,
                )
            }

            Text("BANK SENDERS", Modifier.padding(top = 20.dp, bottom = 8.dp), style = LabelStyle)
            SettingsGroup {
                if (senders.isEmpty()) {
                    Text(
                        "No senders yet.",
                        modifier = Modifier.padding(16.dp),
                        fontSize = 14.sp,
                        color = QuillColors.Text2,
                    )
                } else {
                    senders.forEachIndexed { index, sender ->
                        if (index > 0) HorizontalDivider(color = QuillColors.LineSoft)
                        SenderRow(sender, onRemoveSender)
                    }
                }
            }
            AddSenderButton { showAddSender = true }

            Text(
                "NOTIFICATIONS",
                Modifier.padding(top = 20.dp, bottom = 8.dp),
                style = LabelStyle,
            )
            SettingsGroup {
                SwitchRow(
                    title = "Codes",
                    subtitle = "Tap to copy, no app open",
                    description = "Code notifications",
                    checked = codeNotifications,
                    onCheckedChange = onToggleCodes,
                )
                HorizontalDivider(color = QuillColors.LineSoft)
                SwitchRow(
                    title = "Balance",
                    subtitle = "Delta and new balance",
                    description = "Balance notifications",
                    checked = balanceNotifications,
                    onCheckedChange = onToggleBalance,
                )
                HorizontalDivider(color = QuillColors.LineSoft)
                SwitchRow(
                    title = "Messages",
                    subtitle = "Saved contacts only",
                    description = "Message notifications",
                    checked = messageNotifications,
                    onCheckedChange = onToggleMessages,
                )
            }

            Text("APP", Modifier.padding(top = 20.dp, bottom = 8.dp), style = LabelStyle)
            SettingsGroup {
                ActionRow(
                    title = "Permission guide",
                    subtitle = if (status.ready) {
                        "All five granted"
                    } else {
                        "${status.grantedCount} of 5 granted"
                    },
                    onClick = onOpenGuide,
                )
                HorizontalDivider(color = QuillColors.LineSoft)
                ActionRow(
                    title = "Clear history",
                    subtitle = "$balanceCount balances · $messageCount messages stored",
                    onClick = onClearHistory,
                )
            }
            Spacer(Modifier.height(16.dp))
        }
        SettingsFooter()
    }

    if (showAddSender) {
        AddSenderDialog(
            senderAddresses = senders.map { it.address },
            onAdd = onAddSender,
            onDismiss = { showAddSender = false },
        )
    }
}

@Composable
private fun SettingsHeader(onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(start = 8.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clickable(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = "Back" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_left),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = QuillColors.Text2,
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            "Settings",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.16.sp,
            color = QuillColors.Text,
        )
    }
}

@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(QuillColors.Surface1)
            .border(1.dp, QuillColors.Line, CardShape),
        content = content,
    )
}

@Composable
private fun SenderRow(sender: Sender, onRemove: (Long) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                sender.label,
                fontSize = 14.sp,
                lineHeight = 18.2.sp,
                color = QuillColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                sender.address,
                modifier = Modifier.padding(top = 2.dp),
                fontSize = 12.sp,
                lineHeight = 15.6.sp,
                color = QuillColors.Text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier
                .size(32.dp)
                .clip(ButtonShape)
                .clickable(role = Role.Button) { onRemove(sender.id) }
                .semantics {
                    contentDescription = "Remove ${sender.label} ${sender.address}"
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = QuillColors.Outline,
            )
        }
    }
}

@Composable
private fun AddSenderButton(onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .height(44.dp)
            .clip(CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .drawBehind {
                val stroke = 1.dp.toPx()
                drawRoundRect(
                    color = QuillColors.LineStrong,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(5.dp.toPx(), 5.dp.toPx()),
                        ),
                    ),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.ic_plus),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = QuillColors.Text2,
            )
            Spacer(Modifier.width(8.dp))
            Text("Add sender", fontSize = 13.sp, color = QuillColors.Text2)
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 14.sp,
                lineHeight = 18.2.sp,
                color = QuillColors.Text,
            )
            Text(
                subtitle,
                modifier = Modifier.padding(top = 2.dp),
                fontSize = 12.sp,
                lineHeight = 15.6.sp,
                color = QuillColors.Text2,
            )
        }
        Box(
            Modifier
                .size(48.dp)
                .toggleable(
                    value = checked,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                )
                .semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            SwitchVisual(checked)
        }
    }
}

@Composable
private fun SwitchVisual(checked: Boolean) {
    Box(
        Modifier
            .width(40.dp)
            .height(24.dp)
            .clip(CircleShape)
            .background(if (checked) QuillColors.Primary else QuillColors.Surface3)
            .border(
                1.dp,
                if (checked) QuillColors.Primary else QuillColors.LineStrong,
                CircleShape,
            ),
    ) {
        Box(
            Modifier
                .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = 2.dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(if (checked) QuillColors.OnPrimary else QuillColors.Outline),
        )
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    value: String? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = title }
            .padding(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 14.sp,
                lineHeight = 18.2.sp,
                color = QuillColors.Text,
            )
            Text(
                subtitle,
                modifier = Modifier.padding(top = 2.dp),
                fontSize = 12.sp,
                lineHeight = 15.6.sp,
                color = QuillColors.Text2,
            )
        }
        if (value != null) {
            Text(
                value,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = QuillColors.Profit,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = QuillColors.Outline,
        )
    }
}

@Composable
private fun SettingsFooter() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Quill ${BuildConfig.VERSION_NAME}",
            fontSize = 11.sp,
            lineHeight = 19.8.sp,
            color = QuillColors.Text2,
            textAlign = TextAlign.Center,
        )
        Text(
            "No internet permission · Nothing leaves this phone",
            fontSize = 11.sp,
            lineHeight = 19.8.sp,
            color = QuillColors.Text2,
            textAlign = TextAlign.Center,
        )
    }
}
