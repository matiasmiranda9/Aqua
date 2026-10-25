package cl.duoc.aquacheck.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.model.NivelSalud
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.ui.theme.Ambar
import cl.duoc.aquacheck.ui.theme.Rojo
import cl.duoc.aquacheck.ui.theme.Verde

// Etiqueta de color reutilizable (la "píldora" del semáforo).
@Composable
fun Etiqueta(texto: String, color: Color) {
    Surface(color = color, shape = RoundedCornerShape(50)) {
        Text(texto, color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
    }
}

@Composable
fun SemaforoResultado(r: Resultado) = Etiqueta(
    r.texto,
    when (r) {
        Resultado.CUMPLE -> Verde
        Resultado.OBSERVADO -> Ambar
        Resultado.REQUIERE_REVISION -> Rojo
    }
)

@Composable
fun SemaforoSalud(n: NivelSalud) = Etiqueta(
    "Salud: ${n.texto}",
    when (n) {
        NivelSalud.NORMAL -> Verde
        NivelSalud.ATENCION -> Ambar
        NivelSalud.CRITICO -> Rojo
    }
)