package app.offline.player.ui

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private data class Palette(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val onBackground: Color,
    val onSurfaceVariant: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val outline: Color,
    val error: Color,
)

private fun light(
    background: Long,
    surface: Long,
    variant: Long,
    ink: Long,
    soft: Long,
    accent: Long,
    onAccent: Long,
    container: Long,
    onContainer: Long,
    outline: Long,
): Palette = Palette(
    background = Color(background),
    surface = Color(surface),
    surfaceVariant = Color(variant),
    onBackground = Color(ink),
    onSurfaceVariant = Color(soft),
    accent = Color(accent),
    onAccent = Color(onAccent),
    accentContainer = Color(container),
    onAccentContainer = Color(onContainer),
    outline = Color(outline),
    error = Color(0xFFB3261E),
)

private fun dark(
    background: Long,
    surface: Long,
    variant: Long,
    ink: Long,
    soft: Long,
    accent: Long,
    onAccent: Long,
    container: Long,
    onContainer: Long,
    outline: Long,
): Palette = Palette(
    background = Color(background),
    surface = Color(surface),
    surfaceVariant = Color(variant),
    onBackground = Color(ink),
    onSurfaceVariant = Color(soft),
    accent = Color(accent),
    onAccent = Color(onAccent),
    accentContainer = Color(container),
    onAccentContainer = Color(onContainer),
    outline = Color(outline),
    error = Color(0xFFFFB4AB),
)

private val palettes: Map<String, Palette> = mapOf(
    "netease-light" to light(0xFFF7F7F7, 0xFFFFFFFF, 0xFFF0F0F0, 0xFF222222, 0xFF6B6B6B, 0xFFE72D2C, 0xFFFFFFFF, 0xFFFDECEC, 0xFF8C1515, 0xFFE4E4E4),
    "qq-light" to light(0xFFF6FBF8, 0xFFFFFFFF, 0xFFE7F6EE, 0xFF163028, 0xFF5C7268, 0xFF1FAF6B, 0xFFFFFFFF, 0xFFD8F5E6, 0xFF0C5C38, 0xFFD5E6DC),
    "spotify-dark" to dark(0xFF121212, 0xFF181818, 0xFF242424, 0xFFFFFFFF, 0xFFB3B3B3, 0xFF1DB954, 0xFF04140A, 0xFF143D24, 0xFFB8F5CC, 0xFF2E2E2E),
    "minimal-white" to light(0xFFFFFFFF, 0xFFFFFFFF, 0xFFF1F5F9, 0xFF0F172A, 0xFF64748B, 0xFF334155, 0xFFFFFFFF, 0xFFE2E8F0, 0xFF1E293B, 0xFFE2E8F0),
    "netease-dark" to dark(0xFF121212, 0xFF1C1C1C, 0xFF262626, 0xFFF5F5F5, 0xFFB0B0B0, 0xFFEC4141, 0xFFFFFFFF, 0xFF4A1C1C, 0xFFFFD6D6, 0xFF333333),
    "midnight-blue" to dark(0xFF0B1220, 0xFF121A2B, 0xFF1A2740, 0xFFE8EEF8, 0xFF9AABC4, 0xFF5B8DEF, 0xFF061018, 0xFF1C335C, 0xFFD6E4FF, 0xFF2A3B58),
    "graphite" to dark(0xFF1C1C1E, 0xFF2C2C2E, 0xFF3A3A3C, 0xFFF2F2F7, 0xFFAEAEB2, 0xFFD0D0D6, 0xFF1C1C1E, 0xFF48484A, 0xFFF2F2F7, 0xFF48484A),
    "mist-blue" to light(0xFFE7EEF2, 0xFFF4F8FA, 0xFFD5E2E8, 0xFF24343C, 0xFF5E7380, 0xFF5E7C8A, 0xFFFFFFFF, 0xFFD0DEE4, 0xFF2C4450, 0xFFC5D4DC),
    "forest" to dark(0xFF0E1612, 0xFF15201A, 0xFF1C2C24, 0xFFE7F2EB, 0xFF9BB5A6, 0xFF3DDC97, 0xFF062016, 0xFF1B4332, 0xFFC8F5DF, 0xFF2A4036),
    "dusk-purple" to dark(0xFF16121C, 0xFF1E1828, 0xFF2A2236, 0xFFF3EEF8, 0xFFB7A8C9, 0xFFC4A7F5, 0xFF1A1224, 0xFF3C2E55, 0xFFEDE4FF, 0xFF3A3148),
)

private val Type = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 28.sp, letterSpacing = (-0.4).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
)

@Composable
fun LocalMusicTheme(themeId: String, content: @Composable () -> Unit) {
    val spec = ThemeCatalog.spec(themeId)
    val palette = palettes.getValue(spec.id)
    val scheme = if (spec.dark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = palette.onAccentContainer,
            secondary = palette.onSurfaceVariant,
            onSecondary = palette.background,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            onSurface = palette.onBackground,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.onSurfaceVariant,
            outline = palette.outline,
            error = palette.error,
            onError = if (spec.dark) Color(0xFF3F1D18) else Color.White,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentContainer,
            onPrimaryContainer = palette.onAccentContainer,
            secondary = palette.onSurfaceVariant,
            onSecondary = Color.White,
            background = palette.background,
            onBackground = palette.onBackground,
            surface = palette.surface,
            onSurface = palette.onBackground,
            surfaceVariant = palette.surfaceVariant,
            onSurfaceVariant = palette.onSurfaceVariant,
            outline = palette.outline,
            error = palette.error,
            onError = Color.White,
        )
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !spec.dark
                isAppearanceLightNavigationBars = !spec.dark
            }
        }
    }
    MaterialTheme(colorScheme = scheme, typography = Type, content = content)
}
