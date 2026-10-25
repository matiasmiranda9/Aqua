package cl.duoc.aquacheck.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Semáforo de estados (se mantienen igual para la lógica de la app)
val Verde = Color(0xFF2E7D32)
val Ambar = Color(0xFFB26A00)
val Rojo = Color(0xFFC62828)

// Tu Paleta Personalizada
val AzulMarino = Color(0xFF0D47A1)
val Naranja = Color(0xFFFF6D00)
val FondoClaro = Color(0xFFF5F7FA)

private val Colores = lightColorScheme(
    primary = AzulMarino,
    secondary = Naranja,
    tertiary = Naranja, // Usamos naranja para resaltar botones secundarios o chips
    background = FondoClaro,
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = Color(0xFF1A1A1A),
    onSurface = Color(0xFF1A1A1A)
)

@Composable
fun AquaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colores, content = content)
}