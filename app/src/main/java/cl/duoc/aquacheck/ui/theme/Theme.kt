package cl.duoc.aquacheck.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Verde = Color(0xFF216340)
val Ambar = Color(0xFF8F5000)
val Rojo = Color(0xFFB32632)

val AzulMarino = Color(0xFF103C53)
val Naranja = Color(0xFFC66022)
val FondoClaro = Color(0xFFF0F5F5)

private val Colores = lightColorScheme(
    primary = AzulMarino,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6ECF3),
    onPrimaryContainer = Color(0xFF0D3447),
    secondary = Color(0xFF126960),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCF0EA),
    onSecondaryContainer = Color(0xFF10473F),
    tertiary = Naranja,
    onTertiary = Color(0xFF1D0D03),
    tertiaryContainer = Color(0xFFFFE5D4),
    onTertiaryContainer = Color(0xFF71350B),
    background = FondoClaro,
    onBackground = Color(0xFF132D36),
    surface = Color(0xFFF8FBFA),
    onSurface = Color(0xFF132D36),
    surfaceVariant = Color(0xFFE1ECEC),
    onSurfaceVariant = Color(0xFF3B545A),
    surfaceContainerLow = Color(0xFFF5F9F8),
    surfaceContainer = Color(0xFFE9F1F0),
    surfaceContainerHigh = Color(0xFFDDEAE9),
    outline = Color(0xFF657D80),
    outlineVariant = Color(0xFFD0DFDE),
    error = Rojo,
    onError = Color.White,
    errorContainer = Color(0xFFFCE8E8),
    onErrorContainer = Color(0xFF751823)
)

@Composable
fun AquaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colores, typography = Typography, content = content)
}
