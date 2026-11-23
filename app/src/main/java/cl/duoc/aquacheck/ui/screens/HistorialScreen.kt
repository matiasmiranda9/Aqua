package cl.duoc.aquacheck.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.data.EstadoSincronizacion
import cl.duoc.aquacheck.data.FaseFaena
import cl.duoc.aquacheck.data.Sincronizacion
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.model.visiblePara
import cl.duoc.aquacheck.ui.components.SemaforoResultado
import cl.duoc.aquacheck.viewmodel.HistorialViewModel

@Composable
fun HistorialScreen(
    vm: HistorialViewModel,
    puedeCrear: Boolean,
    rol: Rol,
    estados: Map<Int, Sincronizacion>,
    enLinea: Boolean,
    onReintentar: () -> Unit,
    onNuevo: () -> Unit,
    onDetalle: (Int) -> Unit,
    onVolver: () -> Unit
) {
    val todos by vm.registros.collectAsState()
    val registros = todos.filter { it.visiblePara(rol) }
    val textoBusqueda by vm.textoBusqueda.collectAsState()
    val filtroEstado by vm.filtroEstado.collectAsState()

    PantallaOperacion("Historial de faenas", onVolver) { modifier ->
        Column(modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!enLinea) Text("Modo offline · Los cambios se guardan en este teléfono.",
                color = MaterialTheme.colorScheme.tertiary)
            if (enLinea && estados.values.any {
                    it.estado == EstadoSincronizacion.ERROR || it.estado == EstadoSincronizacion.PENDIENTE
                }) {
                TextButton(onClick = onReintentar) { Text("Reintentar sincronización") }
            }
            OutlinedTextField(
                textoBusqueda, vm::actualizarBusqueda, Modifier.fillMaxWidth(),
                label = { Text("Buscar buzo, centro o faena") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(filtroEstado == null, { vm.actualizarFiltro(null) }, { Text("Todos") })
                Resultado.entries.forEach { resultado ->
                    FilterChip(filtroEstado == resultado, { vm.actualizarFiltro(resultado) }, {
                        Text(when (resultado) {
                            Resultado.CUMPLE -> "Verde"
                            Resultado.OBSERVADO -> "Amarillo"
                            Resultado.REQUIERE_REVISION -> "Rojo"
                        })
                    })
                }
            }
            if (puedeCrear) Button(onClick = onNuevo) { Text("Nuevo prechequeo") }
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (registros.isEmpty()) item { Text("No se encontraron registros.") }
                items(registros, key = { it.id }) { registro ->
                    val estado = estados[registro.id]
                    TarjetaOperacion(registro.buzo, Icons.Default.History) {
                        Text("${registro.centro} · ${registro.fecha}")
                        SemaforoResultado(registro.resultado)
                        val tocable = enLinea && (estado?.estado == EstadoSincronizacion.PENDIENTE ||
                            estado?.estado == EstadoSincronizacion.ERROR)
                        if (tocable) {
                            TextButton(onClick = onReintentar) { Text("${estado.textoEstado()} · Sincronizar ahora") }
                        } else {
                            Text(estado.textoEstado(), color = MaterialTheme.colorScheme.primary)
                        }
                        if (estado?.estado == EstadoSincronizacion.SINCRONIZADO) {
                            when (estado.fase) {
                                FaseFaena.APROBADA -> Text("Aprobada por el servidor")
                                FaseFaena.EN_CURSO -> Text("Inicio confirmado")
                                FaseFaena.FINALIZADA -> Text("Bitácora confirmada")
                                FaseFaena.BLOQUEADA -> Text("Faena bloqueada", color = MaterialTheme.colorScheme.error)
                                FaseFaena.ARCHIVADA -> Text("Faena archivada")
                                FaseFaena.BORRADOR -> Unit
                            }
                        }
                        estado?.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        TextButton(onClick = { onDetalle(registro.id) }) { Text("Ver detalle") }
                    }
                }
            }
        }
    }
}
