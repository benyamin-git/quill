package com.benyamin.quill.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benyamin.quill.ui.theme.MonoFamily
import com.benyamin.quill.ui.theme.QuillColors

internal val LabelStyle = TextStyle(
    fontFamily = MonoFamily,
    fontSize = 12.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = 1.68.sp,
    color = QuillColors.Text2,
)

internal val CardShape = RoundedCornerShape(12.dp)
internal val ButtonShape = RoundedCornerShape(8.dp)
