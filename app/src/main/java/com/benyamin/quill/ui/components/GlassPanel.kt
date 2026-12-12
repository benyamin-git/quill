package com.benyamin.quill.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.benyamin.quill.ui.theme.QuillColors
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * The one blurred glass tier. Sub-cards stay tint-only; never nest glass in glass.
 */
@Composable
fun GlassPanel(
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    shape: Shape = CardShape,
    content: @Composable BoxScope.() -> Unit,
) {
    val style = remember {
        HazeBlurStyle {
            blurRadius(9.dp)
            colorEffects(listOf(HazeColorEffect.tint(QuillColors.GlassPanel)))
            fallbackColorEffect(HazeColorEffect.tint(QuillColors.Surface1.copy(alpha = 0.96f)))
            noiseFactor(0f)
        }
    }
    Box(
        modifier = modifier
            .shadow(
                elevation = QuillColors.GlassLift,
                shape = shape,
                clip = false,
                ambientColor = QuillColors.GlassShadow,
                spotColor = QuillColors.GlassShadow,
            )
            .clip(shape)
            .hazeBlur(input = HazeInput.Sources(hazeState), style = style)
            .background(
                Brush.linearGradient(
                    colors = listOf(QuillColors.GlassSheen, Color.Transparent),
                    start = Offset.Zero,
                    end = Offset.Infinite,
                ),
            )
            .border(1.dp, QuillColors.Line, shape)
            .drawWithContent {
                drawContent()
                drawLine(
                    color = QuillColors.GlassEdge,
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx(),
                )
            },
        content = content,
    )
}
