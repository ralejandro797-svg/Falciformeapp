package org.alertaycuidado.falciforme.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AppColors {
    val SosRed = Color(0xFFB71C1C)
    val SosRedDark = Color(0xFF7F0000)
    val SosRedContainer = Color(0xFFFFEBEE)
    val AmberAlert = Color(0xFFE65100)
    val AmberContainer = Color(0xFFFFF3E0)
    val SafeGreen = Color(0xFF1B5E20)
    val SafeGreenContainer = Color(0xFFE8F5E9)
    val ClinicalBlue = Color(0xFF0D47A1)
    val ClinicalBlueContainer = Color(0xFFE3F2FD)
    val TealSupport = Color(0xFF00695C)
    val TealContainer = Color(0xFFE0F2F1)
}

private val LightColors = lightColorScheme(
    primary = AppColors.SosRed,
    onPrimary = Color.White,
    primaryContainer = AppColors.SosRedContainer,
    onPrimaryContainer = Color(0xFF410002),
    secondary = AppColors.ClinicalBlue,
    onSecondary = Color.White,
    secondaryContainer = AppColors.ClinicalBlueContainer,
    onSecondaryContainer = Color(0xFF001D36),
    tertiary = AppColors.TealSupport,
    onTertiary = Color.White,
    tertiaryContainer = AppColors.TealContainer,
    onTertiaryContainer = Color(0xFF00201C),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF1A1C1E),
    surface = Color.White,
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFF1F3F6),
    onSurfaceVariant = Color(0xFF44474E),
    outline = Color(0xFF74777F)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB4AB),
    onPrimary = Color(0xFF690005),
    primaryContainer = Color(0xFF93000A),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFA6C8FF),
    onSecondary = Color(0xFF003063),
    secondaryContainer = Color(0xFF00468C),
    onSecondaryContainer = Color(0xFFD5E3FF),
    tertiary = Color(0xFF7ED8CA),
    onTertiary = Color(0xFF003730),
    tertiaryContainer = Color(0xFF005046),
    onTertiaryContainer = Color(0xFF9AF5E6),
    background = Color(0xFF121316),
    onBackground = Color(0xFFE3E2E6),
    surface = Color(0xFF1A1C20),
    onSurface = Color(0xFFE3E2E6),
    surfaceVariant = Color(0xFF2B2E35),
    onSurfaceVariant = Color(0xFFC4C6D0),
    outline = Color(0xFF8E9099)
)

@Composable
fun AlertaYCuidadoFalciformeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
