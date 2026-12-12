package com.benyamin.quill.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.benyamin.quill.ui.theme.QuillColors

/** The approved quiet field: one cool pool and a vignette on the OLED page. */
@Composable
fun QuietField(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(QuillColors.Background)
        val center = Offset(size.width / 2f, size.height * 0.46f)
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0f to QuillColors.GlassPool,
                    0.52f to QuillColors.GlassPool.copy(alpha = 0.05f),
                    0.78f to Color.Transparent,
                ),
                center = center,
                radius = size.height * 0.62f,
            ),
        )
        drawRect(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.55f to Color.Transparent,
                    1f to QuillColors.GlassScrim,
                ),
                center = center,
                radius = maxOf(size.width, size.height) * 0.75f,
            ),
        )
    }
}
