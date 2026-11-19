package cl.duoc.aquacheck.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.ui.theme.Ambar
import cl.duoc.aquacheck.ui.theme.Rojo
import cl.duoc.aquacheck.ui.theme.Verde

@Composable
fun Etiqueta(texto: String, color: Color, icono: ImageVector? = null) {
    Surface(color = color, shape = RoundedCornerShape(50), contentColor = Color.White) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icono?.let { Icon(it, contentDescription = null, modifier = Modifier.size(17.dp)) }
            Text(texto, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun SemaforoResultado(resultado: Resultado) {
    when (resultado) {
        Resultado.CUMPLE -> Etiqueta(resultado.texto, Verde, Icons.Default.CheckCircle)
        Resultado.OBSERVADO -> Etiqueta(resultado.texto, Ambar, Icons.Default.Warning)
        Resultado.REQUIERE_REVISION -> Etiqueta(resultado.texto, Rojo, Icons.Default.Error)
    }
}
