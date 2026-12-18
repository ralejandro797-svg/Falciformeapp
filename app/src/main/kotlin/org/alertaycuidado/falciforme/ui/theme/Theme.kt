package org.alertaycuidado.falciforme.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign

enum class AppThemeMode(val storageKey: String, val label: String) {
    SYSTEM("SYSTEM", "📱 Auto"),
    LIGHT("LIGHT", "☀️ Claro"),
    DARK("DARK", "🌙 Oscuro");

    companion object {
        fun fromStorageKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

private val LocalIsDarkTheme = staticCompositionLocalOf { false }

/**
 * Paleta semántica adaptativa Claro/Oscuro para Alerta y Cuidado Falciforme.
 * Evita tonos rosa pastel en modo oscuro y garantiza contraste alto en tarjetas y botones.
 */
object AppColors {
    val isDark: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalIsDarkTheme.current

    // Colores sólidos de marca y botones con texto blanco fijo
    val BrandTopBarRed = Color(0xFFB71C1C)
    val BrandSosRedPressed = Color(0xFF7F0000)
    val SolidRedButton = Color(0xFFC62828)
    val SolidBlueButton = Color(0xFF1565C0)
    val SolidGreenButton = Color(0xFF2E7D32)
    val SolidTealButton = Color(0xFF00695C)

    // Acentos semánticos sobre superficie (adaptados al fondo claro u oscuro)
    val SosRed: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFFFF6B6B) else Color(0xFFB71C1C)

    val AmberAlert: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFFFFB74D) else Color(0xFFC65100)

    val SafeGreen: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFF66BB6A) else Color(0xFF1B5E20)

    val ClinicalBlue: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFF64B5F6) else Color(0xFF0D47A1)

    val TealSupport: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFF4DB6AC) else Color(0xFF00695C)

    // Contenedores suaves con su color de texto garantizado
    val SosRedContainer: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFF3A1417) else Color(0xFFFFEBEE)

    val OnSosRedContainer: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFFFFECEE) else Color(0xFF410002)

    val AmberContainer: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFF36240B) else Color(0xFFFFF3E0)

    val OnAmberContainer: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFFFFF0D6) else Color(0xFF4E2600)

    val SafeGreenContainer: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFF132D19) else Color(0xFFE8F5E9)

    val OnSafeGreenContainer: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFFE4F7E7) else Color(0xFF103A13)

    val ClinicalBlueContainer: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFF12263F) else Color(0xFFE3F2FD)

    val OnClinicalBlueContainer: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFFE3F2FD) else Color(0xFF0D2E5C)

    val TealContainer: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFF0F2D2A) else Color(0xFFE0F2F1)

    val OnTealContainer: Color
        @Composable
        @ReadOnlyComposable
        get() = if (isDark) Color(0xFFE0F7F4) else Color(0xFF00201C)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF0D47A1),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4FF),
    onPrimaryContainer = Color(0xFF001B3D),
    secondary = Color(0xFF1565C0),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6E4FF),
    onSecondaryContainer = Color(0xFF001D36),
    tertiary = Color(0xFF00695C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F2F1),
    onTertiaryContainer = Color(0xFF00201C),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF1A1C1E),
    surface = Color.White,
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFF1F3F6),
    onSurfaceVariant = Color(0xFF44474E),
    outline = Color(0xFF74777F),
    outlineVariant = Color(0xFFD5D8E0)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF64B5F6),
    onPrimary = Color(0xFF002F5E),
    primaryContainer = Color(0xFF0F3B68),
    onPrimaryContainer = Color(0xFFD8E9FF),
    secondary = Color(0xFF82B1FF),
    onSecondary = Color(0xFF002B5C),
    secondaryContainer = Color(0xFF153961),
    onSecondaryContainer = Color(0xFFDCE9FF),
    tertiary = Color(0xFF4DB6AC),
    onTertiary = Color(0xFF003730),
    tertiaryContainer = Color(0xFF0E3D37),
    onTertiaryContainer = Color(0xFFD9F7F3),
    background = Color(0xFF111317),
    onBackground = Color(0xFFE6E8EE),
    surface = Color(0xFF191C22),
    onSurface = Color(0xFFE6E8EE),
    surfaceVariant = Color(0xFF252932),
    onSurfaceVariant = Color(0xFFC5C9D3),
    outline = Color(0xFF8B909C),
    outlineVariant = Color(0xFF393E4A)
)

private val DefaultTypography = Typography()
private val AppTypography = DefaultTypography.copy(
    titleLarge = DefaultTypography.titleLarge.copy(textAlign = TextAlign.Start),
    titleMedium = DefaultTypography.titleMedium.copy(textAlign = TextAlign.Start),
    titleSmall = DefaultTypography.titleSmall.copy(textAlign = TextAlign.Start),
    bodyLarge = DefaultTypography.bodyLarge.copy(textAlign = TextAlign.Start),
    bodyMedium = DefaultTypography.bodyMedium.copy(textAlign = TextAlign.Justify),
    bodySmall = DefaultTypography.bodySmall.copy(textAlign = TextAlign.Justify),
    labelLarge = DefaultTypography.labelLarge.copy(textAlign = TextAlign.Start),
    labelMedium = DefaultTypography.labelMedium.copy(textAlign = TextAlign.Start),
    labelSmall = DefaultTypography.labelSmall.copy(textAlign = TextAlign.Start)
)

@Composable
fun AlertaYCuidadoFalciformeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = AppTypography,
            content = content
        )
    }
}
