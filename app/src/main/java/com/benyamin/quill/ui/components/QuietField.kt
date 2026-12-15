package com.benyamin.quill.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import com.benyamin.quill.ui.theme.QuillColors
import kotlin.random.Random

/** The approved quiet field: one cool pool and a vignette on the OLED page. */
@Composable
fun QuietField(modifier: Modifier = Modifier) {
    val grainTile = remember { grainTile() }
    val grainPaint = remember(grainTile) {
        Paint().apply {
            shader = BitmapShader(
                grainTile,
                Shader.TileMode.REPEAT,
                Shader.TileMode.REPEAT,
            )
            alpha = (0.02f * 255).toInt()
            isAntiAlias = false
        }
    }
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
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawRect(0f, 0f, size.width, size.height, grainPaint)
        }
    }
}

private fun grainTile(): Bitmap {
    val random = Random(0x51D1)
    val pixels = IntArray(128 * 128) {
        val gray = random.nextInt(256)
        (0xFF shl 24) or (gray shl 16) or (gray shl 8) or gray
    }
    return Bitmap.createBitmap(pixels, 128, 128, Bitmap.Config.ARGB_8888)
}
