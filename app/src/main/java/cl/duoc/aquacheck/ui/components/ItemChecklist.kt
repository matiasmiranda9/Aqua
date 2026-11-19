package cl.duoc.aquacheck.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.ItemChequeo

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemChecklist(item: ItemChequeo, estado: Estado, alElegir: (Estado) -> Unit, indice: Int? = null) {
    Column {
        Text(
            text = item.nombre,
            style = MaterialTheme.typography.titleSmall
        )
        if (item.critico) {
            Text("Control crítico", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Estado.entries.filter { it != Estado.PENDIENTE && (!item.critico || it != Estado.NO_APLICA) }.forEach { opcion ->
                FilterChip(
                    selected = estado == opcion,
                    onClick = { alElegir(opcion) },
                    label = { Text(opcion.texto) },
                    modifier = if (indice == null) Modifier else Modifier.testTag("equipo-$indice-${opcion.name}")
                )
            }
        }
    }
}
