package cl.duoc.aquacheck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.domain.Reglas
import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.ui.components.Fotos
import cl.duoc.aquacheck.ui.components.SemaforoResultado
import cl.duoc.aquacheck.ui.components.SemaforoSalud
import cl.duoc.aquacheck.viewmodel.DetalleViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleScreen(vm: DetalleViewModel, onVolver: () -> Unit) {
    val p by vm.registro.collectAsState()
    Scaffold(topBar = { TopAppBar(title = { Text("Detalle Operativo") }, actions = { TextButton(onVolver) { Text("Volver") } }) }) { padding ->
        val r = p ?: return@Scaffold
        Column(
            Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SemaforoResultado(r.resultado)
            Text("${r.centro} · ${r.fecha}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text("Buzo: ${r.buzo}")
            Text("Supervisor: ${r.supervisor}")

            Text("Checklist", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            for ((item, estado) in CHECKLIST.zip(r.estados)) {
                Text("• ${item.nombre}: ${estado.texto}")
            }
            if (r.observaciones.isNotEmpty()) Text("Observaciones: ${r.observaciones}")
            if (r.fotos.isNotEmpty()) Fotos(r.fotos)

            Text("Salud (Ficticia)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text("Presión: ${r.sistolica}/${r.diastolica} | Saturación: ${r.saturacion}%")
            Text("Frec. Cardíaca: ${r.frecuenciaCardiaca} lpm | Temp: ${r.temperatura}ºC | Glicemia: ${r.glicemia}")

            for (alerta in r.alertasEncuesta) {
                Text("⚠ $alerta", color = MaterialTheme.colorScheme.error)
            }

            SemaforoSalud(Reglas.nivelSalud(r.sistolica, r.diastolica, r.saturacion, r.temperatura, r.frecuenciaCardiaca, r.glicemia, r.alertasEncuesta.size))
        }
    }
}