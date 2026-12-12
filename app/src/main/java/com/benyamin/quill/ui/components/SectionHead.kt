package com.benyamin.quill.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.ui.theme.QuillColors

private val ChipShape = RoundedCornerShape(6.dp)

@Composable
fun SectionHead(label: String, count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = LabelStyle)
        Text(
            "$count",
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = QuillColors.Text2,
            modifier = Modifier
                .clip(ChipShape)
                .background(QuillColors.GlassTile)
                .border(1.dp, QuillColors.Line, ChipShape)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}
