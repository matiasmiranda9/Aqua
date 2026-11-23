package cl.duoc.aquacheck.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.ItemChequeo
import cl.duoc.aquacheck.ui.theme.Ambar
import cl.duoc.aquacheck.ui.theme.Rojo
import cl.duoc.aquacheck.ui.theme.Verde

/**
 * Fila de chequeo simplificada: un toque en ✔ marca «Cumple» y un toque en ✖ marca «No cumple».
 * Los ítems no críticos conservan «Observado» y «No aplica» como acciones secundarias.
 */
@Composable
fun ItemChecklist(item: ItemChequeo, estado: Estado, alElegir: (Estado) -> Unit, indice: Int? = null) {
    val color = colorEstado(estado)
    fun etiqueta(opcion: Estado) = if (indice == null) Modifier else Modifier.testTag("equipo-$indice-${opcion.name}")

    Surface(
        color = color.copy(alpha = if (estado == Estado.PENDIENTE || estado == Estado.NO_APLICA) 0.06f else 0.12f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "${item.nombre}: ${estado.texto}" }
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(iconoEstado(estado), contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        (if (item.critico) "Crítico · " else "") + estado.texto,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (item.critico && estado != Estado.CUMPLE) Rojo else color
                    )
                }
                BotonEstado(Estado.CUMPLE, estado, Verde, Icons.Default.Check, "Cumple", { alElegir(Estado.CUMPLE) }, etiqueta(Estado.CUMPLE))
                BotonEstado(Estado.NO_CUMPLE, estado, Rojo, Icons.Default.Close, "No cumple", { alElegir(Estado.NO_CUMPLE) }, etiqueta(Estado.NO_CUMPLE))
            }
            if (!item.critico) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { alElegir(Estado.OBSERVADO) }, modifier = etiqueta(Estado.OBSERVADO)) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Observado", color = if (estado == Estado.OBSERVADO) Ambar else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { alElegir(Estado.NO_APLICA) }, modifier = etiqueta(Estado.NO_APLICA)) {
                        Text("No aplica", color = if (estado == Estado.NO_APLICA) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun BotonEstado(
    opcion: Estado,
    actual: Estado,
    color: Color,
    icono: ImageVector,
    descripcion: String,
    onClick: () -> Unit,
    modifier: Modifier
) {
    val activo = actual == opcion
    FilledIconButton(
        onClick = onClick,
        modifier = modifier,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = if (activo) color else Color.Transparent,
            contentColor = if (activo) Color.White else color
        )
    ) {
        Icon(icono, contentDescription = descripcion)
    }
}

private fun colorEstado(estado: Estado): Color = when (estado) {
    Estado.CUMPLE -> Verde
    Estado.NO_CUMPLE -> Rojo
    Estado.OBSERVADO -> Ambar
    Estado.PENDIENTE, Estado.NO_APLICA -> Color(0xFF5F6B73)
}

private fun iconoEstado(estado: Estado): ImageVector = when (estado) {
    Estado.CUMPLE -> Icons.Default.Check
    Estado.NO_CUMPLE -> Icons.Default.Close
    Estado.OBSERVADO -> Icons.Default.Visibility
    Estado.PENDIENTE, Estado.NO_APLICA -> Icons.Default.RadioButtonUnchecked
}
