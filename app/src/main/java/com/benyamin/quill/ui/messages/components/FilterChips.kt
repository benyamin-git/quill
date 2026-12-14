package com.benyamin.quill.ui.messages.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.data.messaging.ThreadFilter
import com.benyamin.quill.ui.theme.QuillColors

private val ChipShape = RoundedCornerShape(6.dp)

private fun labelOf(filter: ThreadFilter): String = when (filter) {
    ThreadFilter.ALL -> "All"
    ThreadFilter.CONTACTS -> "Contacts"
    ThreadFilter.UNKNOWN -> "Unknown"
    ThreadFilter.BLOCKED -> "Blocked"
}

@Composable
fun FilterChips(
    selected: ThreadFilter,
    counts: Map<ThreadFilter, Int>,
    onSelect: (ThreadFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ThreadFilter.entries.forEach { filter ->
            val active = filter == selected
            Row(
                Modifier
                    .height(36.dp)
                    .clip(ChipShape)
                    .background(if (active) QuillColors.Primary else QuillColors.Background)
                    .border(1.dp, if (active) QuillColors.Primary else QuillColors.Line, ChipShape)
                    .clickable(role = Role.Tab) { onSelect(filter) }
                    .semantics { this.selected = active }
                    .testTag(chipTag(filter))
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    labelOf(filter),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (active) QuillColors.OnPrimary else QuillColors.Text2,
                )
                Text(
                    "${counts[filter] ?: 0}",
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = (if (active) QuillColors.OnPrimary else QuillColors.Text2)
                        .copy(alpha = if (active) 0.74f else 0.62f),
                )
            }
        }
    }
}

fun chipTag(filter: ThreadFilter): String = "filter-${filter.name.lowercase()}"
