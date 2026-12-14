package com.benyamin.quill.ui.guide

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.benyamin.quill.R
import com.benyamin.quill.permissions.PermissionStatus
import com.benyamin.quill.ui.components.BrandMark
import com.benyamin.quill.ui.components.ButtonShape
import com.benyamin.quill.ui.components.CardShape
import com.benyamin.quill.ui.theme.QuillColors

enum class GuideItem(val permissions: List<String>) {
    DEFAULT_SMS(emptyList()),
    SMS(
        listOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_PHONE_STATE,
        ),
    ),
    NOTIFICATIONS(listOf(Manifest.permission.POST_NOTIFICATIONS)),
    CONTACTS(listOf(Manifest.permission.READ_CONTACTS)),
    BATTERY(emptyList()),
}

@Composable
fun GuideScreen(
    status: PermissionStatus,
    requested: Set<GuideItem>,
    fromSettings: Boolean,
    onRequest: (GuideItem) -> Unit,
    onOpenSettings: (GuideItem) -> Unit,
    onContinue: () -> Unit,
    onBack: (() -> Unit)?,
) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(QuillColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        GuideHeader(fromSettings = fromSettings, onBack = onBack)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Text(
                "FIRST RUN",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.68.sp,
                color = QuillColors.Primary,
            )
            Text(
                "Five things before Quill can work.",
                modifier = Modifier.padding(top = 12.dp),
                fontSize = 24.sp,
                lineHeight = 31.2.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.48).sp,
                color = QuillColors.Text,
            )
            Text(
                "Quill reads messages on this phone. Nothing is uploaded or shared.",
                modifier = Modifier.padding(top = 12.dp),
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = QuillColors.Text2,
            )
            ReadyLine(status, Modifier.padding(top = 16.dp))
            Column(
                Modifier.padding(top = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GuideItem.entries.forEach { item ->
                    GuideCard(
                        item = item,
                        granted = item.granted(status),
                        settings = item.needsSettings(context, requested),
                        onRequest = onRequest,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp),
        ) {
            Text(
                "You can change these later in Android settings.",
                modifier = Modifier.fillMaxWidth(),
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = QuillColors.Text2,
                textAlign = TextAlign.Center,
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(role = Role.Button, onClick = onContinue),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Continue anyway",
                    fontSize = 12.sp,
                    color = QuillColors.Text2,
                    textDecoration = TextDecoration.Underline,
                )
            }
        }
    }
}

@Composable
private fun GuideHeader(fromSettings: Boolean, onBack: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMark()
        if (fromSettings && onBack != null) {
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
        } else {
            Text(
                "SETUP",
                fontSize = 12.sp,
                letterSpacing = 1.68.sp,
                color = QuillColors.Text2,
            )
        }
    }
}

@Composable
private fun ReadyLine(status: PermissionStatus, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(QuillColors.Primary),
        )
        Spacer(Modifier.size(8.dp))
        Text(
            "${status.grantedCount} of 5 ready",
            fontSize = 12.sp,
            color = QuillColors.Text2,
        )
    }
}

@Composable
private fun GuideCard(
    item: GuideItem,
    granted: Boolean,
    settings: Boolean,
    onRequest: (GuideItem) -> Unit,
    onOpenSettings: (GuideItem) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .testTag("guide-item")
            .clip(CardShape)
            .background(QuillColors.Surface1)
            .border(1.dp, QuillColors.Line, CardShape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(ButtonShape)
                .background(QuillColors.Surface3)
                .border(1.dp, QuillColors.Line, ButtonShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(item.iconRes),
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = QuillColors.Primary,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                fontSize = 14.sp,
                lineHeight = 18.2.sp,
                fontWeight = FontWeight.SemiBold,
                color = QuillColors.Text,
            )
            Text(
                item.description,
                modifier = Modifier.padding(top = 4.dp),
                fontSize = 12.sp,
                lineHeight = 17.4.sp,
                color = QuillColors.Text2,
            )
        }
        when {
            granted -> AllowedState()
            item == GuideItem.DEFAULT_SMS -> ActionButton(
                text = "Set default",
                primary = true,
                description = "Set Quill as default SMS app",
                onClick = { onRequest(item) },
            )
            settings -> ActionButton(
                text = "Settings",
                primary = false,
                description = "${item.title} settings",
                onClick = { onOpenSettings(item) },
            )
            else -> ActionButton(
                text = "Allow",
                primary = true,
                description = "Allow ${item.title}",
                onClick = { onRequest(item) },
            )
        }
    }
}

@Composable
private fun AllowedState() {
    Row(
        modifier = Modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_check),
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = QuillColors.Profit,
        )
        Spacer(Modifier.size(4.dp))
        Text(
            "Allowed",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = QuillColors.Profit,
        )
    }
}

@Composable
private fun ActionButton(
    text: String,
    primary: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .height(48.dp)
            .widthIn(min = 84.dp)
            .clip(ButtonShape)
            .background(if (primary) QuillColors.Primary else QuillColors.Surface3)
            .border(
                1.dp,
                if (primary) Color.Transparent else QuillColors.LineStrong,
                ButtonShape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (primary) QuillColors.OnPrimary else QuillColors.Text,
        )
    }
}

private val GuideItem.title: String
    get() = when (this) {
        GuideItem.DEFAULT_SMS -> "Default SMS app"
        GuideItem.SMS -> "SMS access"
        GuideItem.NOTIFICATIONS -> "Notifications"
        GuideItem.CONTACTS -> "Contacts"
        GuideItem.BATTERY -> "Unrestricted battery"
    }

private val GuideItem.description: String
    get() = when (this) {
        GuideItem.DEFAULT_SMS -> "Send texts and keep threads in Quill."
        GuideItem.SMS -> "Read bank codes and balance messages."
        GuideItem.NOTIFICATIONS -> "Show codes and balance changes as alerts."
        GuideItem.CONTACTS -> "Show names instead of numbers."
        GuideItem.BATTERY -> "Keep listening when the screen is off."
    }

private val GuideItem.iconRes: Int
    get() = when (this) {
        GuideItem.DEFAULT_SMS -> R.drawable.ic_phone
        GuideItem.SMS -> R.drawable.ic_message
        GuideItem.NOTIFICATIONS -> R.drawable.ic_bell
        GuideItem.CONTACTS -> R.drawable.ic_user
        GuideItem.BATTERY -> R.drawable.ic_battery
    }

private fun GuideItem.granted(status: PermissionStatus): Boolean = when (this) {
    GuideItem.DEFAULT_SMS -> status.defaultSms
    GuideItem.SMS -> status.sms
    GuideItem.NOTIFICATIONS -> status.notifications
    GuideItem.CONTACTS -> status.contacts
    GuideItem.BATTERY -> status.battery
}

private fun GuideItem.needsSettings(context: Context, requested: Set<GuideItem>): Boolean {
    if (this == GuideItem.DEFAULT_SMS) return false
    if (this == GuideItem.BATTERY) return true
    if (this !in requested) return false
    val activity = context as? Activity ?: return false
    val missing = permissions.filterNot {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
    return missing.isNotEmpty() && missing.none {
        ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
    }
}
