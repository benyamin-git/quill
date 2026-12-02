package com.benyamin.quill.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val QuillColorScheme = darkColorScheme(
    primary = QuillColors.Primary,
    onPrimary = QuillColors.OnPrimary,
    background = QuillColors.Background,
    onBackground = QuillColors.Text,
    surface = QuillColors.Surface1,
    onSurface = QuillColors.Text,
    surfaceVariant = QuillColors.Surface3,
    onSurfaceVariant = QuillColors.Text2,
    outline = QuillColors.Outline,
    error = QuillColors.Loss,
)

@Composable
fun QuillTheme(content: @Composable () -> Unit) {
    // Quill is English-only; the phone's Persian locale must not mirror it.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        MaterialTheme(
            colorScheme = QuillColorScheme,
            typography = QuillTypography,
            content = content,
        )
    }
}
