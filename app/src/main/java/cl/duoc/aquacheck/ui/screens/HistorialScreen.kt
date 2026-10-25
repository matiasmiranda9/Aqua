package cl.duoc.aquacheck.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.ui.components.SemaforoResultado
import cl.duoc.aquacheck.viewmodel.HistorialViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialScreen(
    vm: HistorialViewModel,
    puedeCrear: Boolean,
    onNuevo: () -> Unit,
    onDetalle: (Int) -> Unit,
    onVolver: () -> Unit
) {
    val registros by vm.registros.collectAsState()
    val textoBusqueda by vm.textoBusqueda.collectAsState()
    val filtroEstado by vm.filtroEstado.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Historial") },
                actions = { TextButton(onClick = onVolver) { Text("Volver") } }
            )
        },
        floatingActionButton = {
            if (puedeCrear) ExtendedFloatingActionButton(onClick = onNuevo) { Text("Nuevo pre-chequeo") }
        }
    ) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp)) {

            // Buscador
            OutlinedTextField(
                value = textoBusqueda,
                onValueChange = { vm.actualizarBusqueda(it) },
                label = { Text("Buscar buzo o centro...") },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )

            // Filtros por estado
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filtroEstado == null,
                    onClick = { vm.actualizarFiltro(null) },
                    label = { Text("Todos") }
                )
                Resultado.values().forEach { resultado ->
                    FilterChip(
                        selected = filtroEstado == resultado,
                        onClick = { vm.actualizarFiltro(resultado) },
                        label = { Text(resultado.name.replace("_", " ")) }
                    )
                }
            }

            // Lista de resultados
            if (registros.isEmpty()) {
                Text("No se encontraron registros.", Modifier.padding(vertical = 16.dp))
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(registros) { p ->
                        Card(Modifier.fillMaxWidth().clickable { onDetalle(p.id) }) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${p.centro} · ${p.buzo}", style = MaterialTheme.typography.titleMedium)
                                Text(p.fecha)
                                SemaforoResultado(p.resultado)
                            }
                        }
                    }
                }
            }
        }
    }
}