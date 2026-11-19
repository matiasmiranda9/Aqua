package cl.duoc.aquacheck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.data.Sincronizacion
import cl.duoc.aquacheck.viewmodel.AlertaVisible

@Composable
fun AlertasScreen(
    alertas: List<AlertaVisible>,
    estados: Map<Int, Sincronizacion>,
    puedeRevisar: Boolean,
    procesando: Boolean,
    mensaje: String?,
    onRevisar: (Int) -> Unit,
    onDetalle: (Int) -> Unit,
    onVolver: () -> Unit
) {
    PantallaOperacion("Panel de alertas", onVolver) { modifier ->
        LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Trazabilidad de seguridad", style = MaterialTheme.typography.headlineSmall)
                Text("Consulta observaciones de prechequeo y los excesos detectados en bitácoras.")
            }
            mensaje?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
            if (alertas.isEmpty()) item { Text("Aún no hay alertas registradas.") }
            items(alertas.groupBy { it.preChequeoId to it.postInmersion }.values.toList()) { grupo ->
                val alerta = grupo.first()
                TarjetaOperacion(alerta.titulo, Icons.Default.Warning) {
                    grupo.forEach { Text(it.descripcion, color = MaterialTheme.colorScheme.error) }
                    Text("${alerta.responsable} · ${fechaOperacion(alerta.fecha)}")
                    Text(estados[alerta.preChequeoId].textoEstado(), color = MaterialTheme.colorScheme.primary)
                    if (alerta.postInmersion) {
                        val revisor = alerta.revisadaPor
                        if (revisor != null) {
                            Text("Revisada por $revisor · ${fechaOperacion(alerta.revisionFecha ?: 0)}")
                        } else {
                            Text("Pendiente de revisión del jefe de centro")
                            if (puedeRevisar) OutlinedButton(
                                onClick = { onRevisar(alerta.preChequeoId) },
                                enabled = !procesando
                            ) { Text("Registrar revisión") }
                        }
                    }
                    TextButton(onClick = { onDetalle(alerta.preChequeoId) }) { Text("Ver registro") }
                }
            }
        }
    }
}
