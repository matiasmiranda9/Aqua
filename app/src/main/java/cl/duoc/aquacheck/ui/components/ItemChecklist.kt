package cl.duoc.aquacheck.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.ItemChequeo

// Una fila del checklist: el nombre del ítem y una opción por cada estado posible.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemChecklist(item: ItemChequeo, estado: Estado, alElegir: (Estado) -> Unit) {
    Column {
        Text(if (item.critico) "${item.nombre} (crítico)" else item.nombre)
        // FlowRow pasa a la línea siguiente si las opciones no caben en pantallas angostas
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Una opción por estado, excepto PENDIENTE (es el valor inicial, no una respuesta)
            Estado.entries.filter { it != Estado.PENDIENTE }.forEach { e ->
                FilterChip(selected = estado == e, onClick = { alElegir(e) }, label = { Text(e.texto) })
            }
        }
    }
}