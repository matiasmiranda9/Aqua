package cl.duoc.aquacheck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.domain.Elegibilidad
import cl.duoc.aquacheck.model.CatalogoFaenas
import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.FaenaCatalogo
import cl.duoc.aquacheck.model.FichaBuzo

@Composable
fun CatalogoScreen(
    catalogo: CatalogoFaenas,
    puedeCrear: Boolean,
    catalogoLocal: Boolean,
    onSeleccionar: (FaenaCatalogo, FichaBuzo) -> Unit,
    onVolver: () -> Unit,
    registros: List<PreChequeo> = emptyList()
) {
    var seleccion by rememberSaveable { mutableStateOf<String?>(null) }
    var busqueda by rememberSaveable { mutableStateOf("") }
    val faena = catalogo.faenas.firstOrNull { it.id == seleccion }
    val centros = catalogo.centros.associateBy { it.id }

    PantallaOperacion(if (faena == null) "Centros y faenas" else "Ficha del buzo", onVolver = {
        if (seleccion == null) onVolver() else seleccion = null
    }) { modifier ->
        LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (catalogoLocal) item {
                Text("Catálogo disponible sin conexión", color = MaterialTheme.colorScheme.tertiary,
                    style = MaterialTheme.typography.labelLarge)
            }
            if (faena == null) {
                item {
                    Text(if (puedeCrear) "Selecciona la faena" else "Faenas de simulación",
                        style = MaterialTheme.typography.headlineSmall)
                    Text("Selecciona una faena para consultar las fichas de buzos.")
                }
                items(catalogo.faenas, key = { it.id }) { item ->
                    TarjetaOperacion(item.nombre, Icons.Default.LocationOn) {
                        Text("${centros[item.centroId]?.nombre.orEmpty()} · ${item.id.uppercase()}")
                        Button(onClick = {
                            busqueda = ""
                            seleccion = item.id
                        }) { Text("Ver fichas") }
                    }
                }
                if (catalogo.faenas.isEmpty()) item { Text("No hay faenas disponibles en el catálogo.") }
            } else {
                item {
                    Text(faena.nombre, style = MaterialTheme.typography.headlineSmall)
                    Text(centros[faena.centroId]?.nombre.orEmpty())
                }
                item {
                    OutlinedTextField(busqueda, { busqueda = it }, Modifier.fillMaxWidth(),
                        label = { Text("Buscar por nombre o ficha") }, singleLine = true)
                }
                val fichas = catalogo.buzos.filter {
                    it.nombre.contains(busqueda.trim(), ignoreCase = true) || it.id.contains(busqueda.trim(), ignoreCase = true)
                }
                items(fichas, key = { it.id }) { buzo ->
                    val centroNombre = centros[faena.centroId]?.nombre.orEmpty()
                    val motivos = Elegibilidad.motivos(buzo, faena.centroId, centroNombre)
                    val historial = registros.filter {
                        it.buzoId == buzo.id || it.buzo.equals(buzo.nombre, ignoreCase = true)
                    }
                    var verFicha by rememberSaveable(buzo.id) { mutableStateOf(false) }
                    TarjetaOperacion(buzo.nombre, Icons.Default.AccountCircle) {
                        Text("Ficha ${buzo.id.uppercase()} · ${buzo.edad} años")
                        Text(
                            "Escuela de buceo: " + (buzo.puntajeEscuela?.let { "puntaje $it" } ?: "sin puntaje ni grado"),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            if (buzo.habilitado) "Estado: Habilitado" else "Estado: No habilitado",
                            color = if (buzo.habilitado) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            "Centros: " + buzo.centrosIds.mapNotNull { centros[it]?.nombre }.ifEmpty { listOf("sin centros asociados") }
                                .joinToString(", "),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text("Faenas registradas: ${historial.size}", style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { verFicha = !verFicha }) {
                            Text(if (verFicha) "Ocultar historial y documentos" else "Ver historial y documentos")
                        }
                        if (verFicha) {
                            Text("Carpeta documental (simulada)", style = MaterialTheme.typography.titleSmall)
                            if (buzo.documentos.isEmpty()) Text("Sin documentos cargados.", style = MaterialTheme.typography.bodySmall)
                            buzo.documentos.forEach { Text("• ${it.nombre}: ${it.detalle}", style = MaterialTheme.typography.bodySmall) }
                            Text("Historial de faenas", style = MaterialTheme.typography.titleSmall)
                            if (historial.isEmpty()) Text("Aún no tiene faenas registradas.", style = MaterialTheme.typography.bodySmall)
                            historial.take(5).forEach {
                                Text("• ${it.fecha} · ${it.centro} · ${it.resultado.texto}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (motivos.isNotEmpty()) {
                            Text(
                                "Asignación bloqueada",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.titleSmall
                            )
                            motivos.forEach {
                                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        if (puedeCrear) Button(onClick = { onSeleccionar(faena, buzo) }) {
                            Text(if (motivos.isEmpty()) "Iniciar prechequeo" else "Registrar faena bloqueada")
                        }
                    }
                }
                if (fichas.isEmpty()) item { Text("No se encontraron fichas.") }
            }
        }
    }
}
