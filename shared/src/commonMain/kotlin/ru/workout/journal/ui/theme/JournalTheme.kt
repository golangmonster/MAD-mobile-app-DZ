package ru.workout.journal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF426224),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBC8),
    onPrimaryContainer = Color(0xFF20320E),
    secondary = Color(0xFF5C654F),
    secondaryContainer = Color(0xFFE0EAD3),
    onSecondaryContainer = Color(0xFF25331B),
    background = Color(0xFFFAFAF5),
    onBackground = Color(0xFF22271C),
    surface = Color(0xFFFAFAF5),
    surfaceContainerLow = Color(0xFFF4F6EE),
    surfaceContainer = Color(0xFFECF1E5),
    surfaceContainerHigh = Color(0xFFE5EBDD),
    surfaceContainerHighest = Color(0xFFDDE6D5),
    surfaceVariant = Color(0xFFE6EBDD),
    onSurface = Color(0xFF22271C),
    onSurfaceVariant = Color(0xFF535D4C),
    outline = Color(0xFF727C6B),
    outlineVariant = Color(0xFFCDD6C4),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB7D990),
    onPrimary = Color(0xFF1E2D13),
    primaryContainer = Color(0xFF354D24),
    onPrimaryContainer = Color(0xFFDCEBC8),
    secondary = Color(0xFFC5D2B9),
    secondaryContainer = Color(0xFF303D29),
    onSecondaryContainer = Color(0xFFD8EAC8),
    background = Color(0xFF191D17),
    onBackground = Color(0xFFF0F3E9),
    surface = Color(0xFF191D17),
    surfaceContainerLow = Color(0xFF1D231B),
    surfaceContainer = Color(0xFF242E22),
    surfaceContainerHigh = Color(0xFF2C3729),
    surfaceContainerHighest = Color(0xFF333F2F),
    surfaceVariant = Color(0xFF2C3729),
    onSurface = Color(0xFFF0F3E9),
    onSurfaceVariant = Color(0xFFB8C2AF),
    outline = Color(0xFF8A9781),
    outlineVariant = Color(0xFF3F4A3A),
)

private val DefaultTypography = Typography()
private val JournalTypography = DefaultTypography.copy(
    headlineLarge = DefaultTypography.headlineLarge.copy(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold),
    titleLarge = DefaultTypography.titleLarge.copy(fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = DefaultTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
)

@Composable
fun JournalTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = JournalTypography,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(20.dp),
        ),
        content = content,
    )
}
