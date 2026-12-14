package com.benyamin.quill.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.R
import com.benyamin.quill.ui.theme.QuillColors

enum class QuillTab(
    val route: String,
    val label: String,
    @param:DrawableRes val icon: Int,
) {
    HOME("main", "Home", R.drawable.ic_home),
    MESSAGES("messages", "Messages", R.drawable.ic_message),
    SETTINGS("settings", "Settings", R.drawable.ic_gear),
}

/** Bottom navigation for the three top-level destinations. */
@Composable
fun QuillBottomBar(
    current: QuillTab,
    unread: Boolean,
    onSelect: (QuillTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(QuillColors.Background)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = QuillColors.Line)
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QuillTab.entries.forEach { tab ->
                val active = tab == current
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(role = Role.Tab) { onSelect(tab) }
                        .semantics {
                            selected = active
                            if (tab == QuillTab.MESSAGES && unread && !active) {
                                stateDescription = "Unread"
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box {
                        Row(
                            Modifier
                                .height(32.dp)
                                .clip(CircleShape)
                                .background(if (active) QuillColors.Primary else Color.Transparent)
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(tab.icon),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = if (active) QuillColors.OnPrimary else QuillColors.Text2,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                tab.label,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) QuillColors.OnPrimary else QuillColors.Text2,
                            )
                        }
                        if (tab == QuillTab.MESSAGES && unread && !active) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-8).dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(QuillColors.Background)
                                    .testTag(MESSAGES_UNREAD_DOT),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(QuillColors.Primary),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

const val MESSAGES_UNREAD_DOT = "messages-tab-unread-dot"
