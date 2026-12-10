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
    primary = Color(0xFF34551D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F3A5),
    onPrimaryContainer = Color(0xFF223314),
    secondary = Color(0xFF4F6046),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6EFD9),
    onSecondaryContainer = Color(0xFF2D4225),
    tertiary = Color(0xFF25624D),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDEF0E6),
    onTertiaryContainer = Color(0xFF234A3A),
    background = Color(0xFFF3F4EF),
    onBackground = Color(0xFF1F261B),
    surface = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F9F5),
    surfaceContainer = Color(0xFFF0F2EA),
    surfaceContainerHigh = Color(0xFFE8ECE1),
    surfaceContainerHighest = Color(0xFFDFE5D7),
    surfaceVariant = Color(0xFFE8ECE1),
    onSurface = Color(0xFF1F261B),
    onSurfaceVariant = Color(0xFF4F5B49),
    outline = Color(0xFF717D66),
    outlineVariant = Color(0xFFDDE3D5),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC0E58C),
    onPrimary = Color(0xFF203211),
    primaryContainer = Color(0xFF334727),
    onPrimaryContainer = Color(0xFFE0FAC0),
    secondary = Color(0xFFC5D2B9),
    onSecondary = Color(0xFF2B3527),
    secondaryContainer = Color(0xFF303E29),
    onSecondaryContainer = Color(0xFFDDEFD0),
    tertiary = Color(0xFFA8DDC6),
    onTertiary = Color(0xFF16382B),
    tertiaryContainer = Color(0xFF263F34),
    onTertiaryContainer = Color(0xFFC7EFDC),
    background = Color(0xFF181C16),
    onBackground = Color(0xFFF0F3E9),
    surface = Color(0xFF22281F),
    surfaceContainerLow = Color(0xFF252C22),
    surfaceContainer = Color(0xFF2A3226),
    surfaceContainerHigh = Color(0xFF313B2D),
    surfaceContainerHighest = Color(0xFF394435),
    surfaceVariant = Color(0xFF2C3729),
    onSurface = Color(0xFFF0F3E9),
    onSurfaceVariant = Color(0xFFB8C2AF),
    outline = Color(0xFF8A9781),
    outlineVariant = Color(0xFF3F4A3A),
)

private val DefaultTypography = Typography()
private val JournalTypography = DefaultTypography.copy(
    headlineLarge = DefaultTypography.headlineLarge.copy(
        fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.8f).sp, fontWeight = FontWeight.Bold,
    ),
    headlineMedium = DefaultTypography.headlineMedium.copy(
        fontSize = 27.sp, lineHeight = 32.sp, letterSpacing = (-0.5f).sp, fontWeight = FontWeight.Bold,
    ),
    titleLarge = DefaultTypography.titleLarge.copy(fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = DefaultTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = DefaultTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

@Composable
fun JournalTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = JournalTypography,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(28.dp),
        ),
        content = content,
    )
}
