package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

@Composable
fun DearTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkDearPalette else LightDearPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.textPrimary,
            onPrimary = palette.bgApp,
            secondary = palette.accentCoral,
            onSecondary = palette.chatBubbleOutText,
            background = palette.bgApp,
            onBackground = palette.textPrimary,
            surface = palette.bgSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgPanel,
            onSurfaceVariant = palette.textSecondary,
            error = palette.danger,
            outline = palette.borderStrong
        )
    } else {
        lightColorScheme(
            primary = palette.textPrimary,
            onPrimary = palette.bgSurface,
            secondary = palette.accentCoral,
            onSecondary = palette.chatBubbleOutText,
            background = palette.bgApp,
            onBackground = palette.textPrimary,
            surface = palette.bgSurface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.bgPanel,
            onSurfaceVariant = palette.textSecondary,
            error = palette.danger,
            outline = palette.borderStrong
        )
    }

    CompositionLocalProvider(LocalDearColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DearTypography,
            content = content
        )
    }
}
