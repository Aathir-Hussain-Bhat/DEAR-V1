package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Immutable
data class DearPalette(
    val isDark: Boolean,
    val bgApp: Color,
    val bgList: Color,
    val bgSurface: Color,
    val bgPanel: Color,
    val chatWindowBg: Color,
    val chatWindowHeader: Color,
    val chatWindowBorder: Color,
    val chatWindowTitle: Color,
    val chatWindowSub: Color,
    val chatWinBtnBg: Color,
    val chatWinBtnFg: Color,
    val chatSearchBg: Color,
    val chatBubbleIn: Color,
    val chatBubbleInText: Color,
    val chatBubbleInMeta: Color,
    val chatBubbleOut: Color,
    val chatBubbleOutBorder: Color,
    val chatBubbleOutText: Color,
    val chatBubbleOutMeta: Color,
    val chatDividerBg: Color,
    val accentCoral: Color,
    val accentCoralEnd: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val glassBg: Color,
    val glassBtnBg: Color,
    val glassDockBg: Color,
    val glassBorder: Color,
    val badgeBg: Color,
    val badgeFg: Color,
    val border: Color,
    val borderStrong: Color,
    val online: Color,
    val offline: Color,
    val danger: Color,
    val dangerSoft: Color,
    val warning: Color,
    val statusGreen: Color,
    val favStar: Color
) {
    val heroBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(Color(0xFF8DA9A5), Color(0xFF9FA1C7), Color(0xFFB5BDC4))
        )

    val coralBrush: Brush
        get() = Brush.horizontalGradient(
            colors = listOf(accentCoral, accentCoralEnd)
        )

    val statusRingBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(statusGreen, Color(0xFFF5F7FA))
        )
}

val DarkDearPalette = DearPalette(
    isDark = true,
    bgApp = Color(0xFF060709),
    bgList = Color(0xFF07080B),
    bgSurface = Color(0xFF111318),
    bgPanel = Color(0xFF171A21),
    chatWindowBg = Color(0xFF0C0E13),
    chatWindowHeader = Color(0xFF13161E),
    chatWindowBorder = Color(0x14FFFFFF),
    chatWindowTitle = Color(0xFFF5F7FA),
    chatWindowSub = Color(0xFF8E97A6),
    chatWinBtnBg = Color(0x17FFFFFF),
    chatWinBtnFg = Color(0xFFF5F7FA),
    chatSearchBg = Color(0xFF1B202B),
    chatBubbleIn = Color(0xFF181C24),
    chatBubbleInText = Color(0xFFF2F5FA),
    chatBubbleInMeta = Color(0xFF8B94A3),
    chatBubbleOut = Color(0x29FFFFFF),
    chatBubbleOutBorder = Color(0x38FFFFFF),
    chatBubbleOutText = Color(0xFFFFFFFF),
    chatBubbleOutMeta = Color(0xB8FFFFFF),
    chatDividerBg = Color(0x14FFFFFF),
    accentCoral = Color(0xFFE85550),
    accentCoralEnd = Color(0xFFD93B36),
    textPrimary = Color(0xFFF4F6FA),
    textSecondary = Color(0xFF98A0AD),
    textMuted = Color(0xFF666E7B),
    glassBg = Color(0x1FFFFFFF),
    glassBtnBg = Color(0x2BFFFFFF),
    glassDockBg = Color(0xCC14171E),
    glassBorder = Color(0x3DFFFFFF),
    badgeBg = Color(0xEBFFFFFF),
    badgeFg = Color(0xFF0B0D12),
    border = Color(0x17FFFFFF),
    borderStrong = Color(0x2EFFFFFF),
    online = Color(0xFF2BD46A),
    offline = Color(0xFF68707C),
    danger = Color(0xFFF06262),
    dangerSoft = Color(0x26F06262),
    warning = Color(0xFFFBBF24),
    statusGreen = Color(0xFF34D399),
    favStar = Color(0xFFFACC15)
)

val LightDearPalette = DearPalette(
    isDark = false,
    bgApp = Color(0xFFECEEF2),
    bgList = Color(0xFFF4F5F8),
    bgSurface = Color(0xFFFFFFFF),
    bgPanel = Color(0xFFEEF0F4),
    chatWindowBg = Color(0xFFF4F6F9),
    chatWindowHeader = Color(0xFFFFFFFF),
    chatWindowBorder = Color(0x120F172A),
    chatWindowTitle = Color(0xFF12151B),
    chatWindowSub = Color(0xFF6B7280),
    chatWinBtnBg = Color(0x0F0F172A),
    chatWinBtnFg = Color(0xFF1F2937),
    chatSearchBg = Color(0xFFF3F5F8),
    chatBubbleIn = Color(0xFFFFFFFF),
    chatBubbleInText = Color(0xFF14171C),
    chatBubbleInMeta = Color(0xFF8B929B),
    chatBubbleOut = Color(0xFF171B22),
    chatBubbleOutBorder = Color.Transparent,
    chatBubbleOutText = Color(0xFFFFFFFF),
    chatBubbleOutMeta = Color(0xBDFFFFFF),
    chatDividerBg = Color(0x0F0F172A),
    accentCoral = Color(0xFFE85550),
    accentCoralEnd = Color(0xFFD93B36),
    textPrimary = Color(0xFF14181F),
    textSecondary = Color(0xFF5B6370),
    textMuted = Color(0xFF8C94A1),
    glassBg = Color(0xA6FFFFFF),
    glassBtnBg = Color(0xE614181F),
    glassDockBg = Color(0xCCFFFFFF),
    glassBorder = Color(0x2414181F),
    badgeBg = Color(0xFF14181F),
    badgeFg = Color(0xFFFFFFFF),
    border = Color(0x1414181F),
    borderStrong = Color(0x2614181F),
    online = Color(0xFF2BD46A),
    offline = Color(0xFF68707C),
    danger = Color(0xFFDC2626),
    dangerSoft = Color(0x1AF06262),
    warning = Color(0xFFD97706),
    statusGreen = Color(0xFF34D399),
    favStar = Color(0xFFEAB308)
)

val STATUS_GRADIENTS: List<List<Color>> = listOf(
    listOf(Color(0xFF1E293B), Color(0xFF475569)),
    listOf(Color(0xFF1E4D38), Color(0xFF34D399)),
    listOf(Color(0xFFE34F49), Color(0xFFF59E0B)),
    listOf(Color(0xFF312E81), Color(0xFF6366F1))
)

val LocalDearColors = staticCompositionLocalOf { DarkDearPalette }
