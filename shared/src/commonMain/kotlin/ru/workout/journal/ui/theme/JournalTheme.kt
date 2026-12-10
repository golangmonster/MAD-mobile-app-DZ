package ru.workout.journal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF426224), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBC8), onPrimaryContainer = Color(0xFF20320E),
    secondary = Color(0xFF5C654F), background = Color(0xFFFAFAF5),
    surface = Color(0xFFFAFAF5), surfaceVariant = Color(0xFFEEEEDE),
    onSurface = Color(0xFF22271C), onSurfaceVariant = Color(0xFF626957),
    outline = Color(0xFF777D6C), outlineVariant = Color(0xFFDEE0D2),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFB4D58C), onPrimary = Color(0xFF20320E),
    primaryContainer = Color(0xFF344C1C), onPrimaryContainer = Color(0xFFDCEBC8),
    secondary = Color(0xFFBEC8AD), background = Color(0xFF191C18),
    surface = Color(0xFF191C18), surfaceVariant = Color(0xFF292F24),
    onSurface = Color(0xFFF0F3E8), onSurfaceVariant = Color(0xFFB0B8A2),
    outlineVariant = Color(0xFF3B4334),
)

@Composable
fun JournalTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = Shapes(small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(22.dp)),
        content = content,
    )
}
