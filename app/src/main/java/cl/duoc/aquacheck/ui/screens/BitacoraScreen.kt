package cl.duoc.aquacheck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.data.Sincronizacion
import cl.duoc.aquacheck.domain.MedicionesInmersion
import cl.duoc.aquacheck.domain.ReglasBitacora
import cl.duoc.aquacheck.model.Bitacora
import cl.duoc.aquacheck.model.PreChequeo

@Composable
fun BitacoraScreen(
    registro: PreChequeo,
    bitacora: Bitacora?,
    sincronizacion: Sincronizacion?,
    puedeRegistrar: Boolean,
    procesando: Boolean,
    mensaje: String?,
    onGuardar: (MedicionesInmersion, String, String) -> Unit,
    onVolver: () -> Unit
) {
    var profundidad by rememberSaveable(registro.id) { mutableStateOf("") }
    var tiempo by rememberSaveable(registro.id) { mutableStateOf("") }
    var descenso by rememberSaveable(registro.id) { mutableStateOf("") }
    var ascenso by rememberSaveable(registro.id) { mutableStateOf("") }
    var origen by rememberSaveable(registro.id) { mutableStateOf("SIMULACION") }
    var observaciones by rememberSaveable(registro.id) { mutableStateOf("") }
    val mediciones = ReglasBitacora.mediciones(profundidad, tiempo, descenso, ascenso)
    val alertas = bitacora?.let(ReglasBitacora::alertas)
        ?: mediciones?.let { ReglasBitacora.alertas(it.descenso, it.ascenso) }.orEmpty()

    PantallaOperacion("Bitácora post-inmersión", onVolver) { modifier ->
        LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                TarjetaOperacion(registro.buzo, Icons.AutoMirrored.Filled.Assignment) {
                    Text("${registro.centro} · Faena ${registro.faenaId.uppercase()}")
                    Text(sincronizacion.textoEstado(), color = MaterialTheme.colorScheme.primary)
                }
            }
            if (bitacora != null) {
                item {
                    TarjetaOperacion("Registro de inmersión", Icons.AutoMirrored.Filled.Assignment) {
                        Text("Profundidad de ${bitacora.profundidad} m y tiempo de fondo de ${bitacora.tiempoFondo} min.")
                        Text("Velocidad máxima de descenso: ${bitacora.descenso} m/min")
                        Text("Velocidad máxima de ascenso: ${bitacora.ascenso} m/min")
                        Text(if (bitacora.origen == "CENSUS") "Fuente Census" else "Fuente simulada")
                        Text("${bitacora.responsable} · ${fechaOperacion(bitacora.fechaEpochMillis)}")
                        if (bitacora.observaciones.isNotBlank()) Text(bitacora.observaciones)
                    }
                }
            } else if (puedeRegistrar) {
                item {
                    TarjetaOperacion("Mediciones y origen", Icons.AutoMirrored.Filled.Assignment) {
                        Medicion("Profundidad máxima (m)", profundidad, { profundidad = it })
                        Medicion("Tiempo de fondo (min)", tiempo, { tiempo = it }, KeyboardType.Number)
                        Medicion("Descenso máximo (m/min)", descenso, { descenso = it })
                        Medicion("Ascenso máximo (m/min)", ascenso, { ascenso = it })
                        Text("Origen de la medición")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(origen == "SIMULACION", { origen = "SIMULACION" }, { Text("Simulación") })
                            FilterChip(origen == "CENSUS", { origen = "CENSUS" }, { Text("Census") })
                        }
                        OutlinedTextField(
                            observaciones, { observaciones = it }, Modifier.fillMaxWidth(),
                            label = { Text("Observaciones") }, minLines = 2
                        )
                    }
                }
            } else {
                item { Text("La bitácora se registra después de confirmar el inicio de la faena.") }
            }
            if (alertas.isNotEmpty()) item {
                TarjetaOperacion("Alerta para jefe de centro", Icons.Default.Warning) {
                    alertas.forEach { Text(it, color = MaterialTheme.colorScheme.error) }
                    bitacora?.revisadaPor?.let { Text("Revisión registrada por $it.") }
                }
            }
            if (bitacora == null && puedeRegistrar) item {
                Button(
                    onClick = { mediciones?.let { onGuardar(it, origen, observaciones) } },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = mediciones != null && !procesando
                ) { Text("Guardar bitácora") }
                if (mediciones == null) Text("Ingresa profundidad y tiempo positivos, y velocidades iguales o mayores que cero.")
            }
            mensaje?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
        }
    }
}

@Composable
private fun Medicion(
    etiqueta: String,
    valor: String,
    onCambiar: (String) -> Unit,
    tipo: KeyboardType = KeyboardType.Decimal
) {
    OutlinedTextField(
        value = valor, onValueChange = onCambiar, modifier = Modifier.fillMaxWidth(),
        label = { Text(etiqueta) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = tipo)
    )
}
