package com.benyamin.quill.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.ui.format.relativeTime
import com.benyamin.quill.ui.main.MessageUi
import com.benyamin.quill.ui.theme.QuillColors
import java.time.ZoneId

@Composable
fun MessageCard(message: MessageUi, now: Long, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(QuillColors.GlassPanelSub)
            .border(1.dp, QuillColors.Line, CardShape)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(ButtonShape)
                .background(QuillColors.GlassTile)
                .border(1.dp, QuillColors.Line, ButtonShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                message.initial,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = QuillColors.Text2,
            )
        }
        Column(Modifier.weight(1f)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    message.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = QuillColors.Text,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    relativeTime(now, message.occurredAt, ZoneId.systemDefault()),
                    fontSize = 12.sp,
                    color = QuillColors.Text2,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                message.body,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = QuillColors.TextBody,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
