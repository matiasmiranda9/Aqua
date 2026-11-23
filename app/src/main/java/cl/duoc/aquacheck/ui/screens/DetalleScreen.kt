package cl.duoc.aquacheck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.data.EstadoSincronizacion
import cl.duoc.aquacheck.data.FaseFaena
import cl.duoc.aquacheck.data.Sincronizacion
import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.ui.components.CompararFotos
import cl.duoc.aquacheck.ui.components.Fotos
import cl.duoc.aquacheck.ui.components.SemaforoResultado
import cl.duoc.aquacheck.viewmodel.DetalleViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetalleScreen(
    vm: DetalleViewModel,
    onIniciar: (() -> Unit)? = null,
    onBitacora: (() -> Unit)? = null,
    onAprobar: (() -> Unit)? = null,
    mensajeOperacion: String? = null,
    onSincronizar: (() -> Unit)? = null,
    onVolver: () -> Unit
) {
    val registro by vm.registro.collectAsState()
    val sincronizacion by vm.sincronizacion.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle de la faena") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        val r = registro ?: return@Scaffold
        Column(
            Modifier.padding(padding).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(r.centro, style = MaterialTheme.typography.titleLarge)
                    if (r.faenaId.isNotBlank()) Text("Faena · ${r.faenaId}")
                    SemaforoResultado(r.resultado)
                    EstadoRegistro(r, sincronizacion, onSincronizar)
                    Text("Buzo · ${r.buzo}")
                    Text("Responsable · ${r.supervisor} · ${r.rolResponsable.etiqueta()}")
                    Text("Registro · ${r.fecha}")
                    Text("Simulación académica de buceo.", style = MaterialTheme.typography.bodySmall)
                }
            }

            mensajeOperacion?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            onAprobar?.let { Button(onClick = it, modifier = Modifier.fillMaxWidth()) { Text("Aprobar prechequeo") } }
            onIniciar?.let { Button(onClick = it, modifier = Modifier.fillMaxWidth()) { Text("Iniciar faena") } }
            onBitacora?.let { OutlinedButton(onClick = it, modifier = Modifier.fillMaxWidth()) { Text("Abrir bitácora post-inmersión") } }

            val motivos = (r.motivos + sincronizacion?.motivosServidor.orEmpty()).distinct()
            if (motivos.isNotEmpty()) {
                SeccionDetalle("Motivos de la evaluación", Icons.Default.HealthAndSafety) {
                    motivos.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }

            SeccionDetalle("Checklist de seguridad", Icons.Default.Checklist) {
                CHECKLIST.zip(r.estados).forEach { (item, estado) ->
                    Text("${item.nombre} · ${estado.texto}")
                }
                if (r.observaciones.isNotBlank()) {
                    Text("Observaciones", style = MaterialTheme.typography.titleSmall)
                    Text(r.observaciones)
                }
            }

            if (r.evidencias.isNotEmpty() || r.fotos.isNotEmpty()) {
                SeccionDetalle("Evidencias fotográficas", Icons.Default.PhotoCamera) {
                    if (r.evidencias.isEmpty()) Fotos(r.fotos)
                    r.evidencias.forEachIndexed { indice, evidencia ->
                        if (indice > 0) HorizontalDivider()
                        Text(evidencia.equipo.texto, style = MaterialTheme.typography.titleSmall)
                        CompararFotos(evidencia.ruta, evidencia.rutaReferencia, evidencia.equipo.texto)
                        val fecha = formatoCaptura.format(Instant.ofEpochMilli(evidencia.fechaEpochMillis))
                        Text("${evidencia.estado.texto} · $fecha · ${evidencia.responsable}")
                        if (evidencia.observacion.isNotBlank()) Text(evidencia.observacion)
                    }
                }
            }

            SeccionDetalle("Salud y encuesta simuladas", Icons.Default.HealthAndSafety) {
                Text("Edad · ${r.edad?.toString() ?: "Sin registrar"}")
                Text("IMC · ${r.imc?.toString() ?: "Sin registrar"}")
                Text("Escuela de Calbuco · ${r.puntajeCalbuco?.toString() ?: "Sin registrar"}")
                Text("Examen preocupacional · ${r.examenVigente.etiquetaVigencia()}")
                Text("Test de esfuerzo · ${r.testEsfuerzoVigente.etiquetaVigencia()}")
                Text("Presión · ${r.sistolica.medicion()}/${r.diastolica.medicion()}")
                Text("Oxígeno · ${r.saturacion.medicion()} % · Pulso · ${r.frecuenciaCardiaca.medicion()} lpm")
                Text("Temperatura · ${r.temperatura.medicion()} °C · Glicemia · ${r.glicemia.medicion()}")
                if (r.encuestaRespondida && r.alertasEncuesta.isEmpty()) Text("Encuesta sin respuestas afirmativas")
                if (!r.encuestaRespondida) Text("Encuesta pendiente de confirmar")
                r.alertasEncuesta.forEach { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
private fun EstadoRegistro(registro: PreChequeo, sincronizacion: Sincronizacion?, onSincronizar: (() -> Unit)?) {
    val etiqueta = when (sincronizacion?.estado) {
        EstadoSincronizacion.PENDIENTE -> "Pendiente de sincronizar"
        EstadoSincronizacion.ERROR -> "Error de sincronización"
        EstadoSincronizacion.CONFLICTO -> "Conflicto de sincronización"
        EstadoSincronizacion.SINCRONIZADO -> "Sincronizado"
        null -> if (registro.faenaId.isBlank()) "Registro local histórico" else "Pendiente de sincronizar"
    }
    Text(etiqueta, style = MaterialTheme.typography.labelLarge)
    val porSincronizar = sincronizacion?.estado.let { it == EstadoSincronizacion.PENDIENTE || it == EstadoSincronizacion.ERROR }
    if (porSincronizar && onSincronizar != null) {
        Button(onClick = onSincronizar, modifier = Modifier.fillMaxWidth()) { Text("Sincronizar ahora") }
    }
    if (sincronizacion?.estado == EstadoSincronizacion.SINCRONIZADO) {
        Text(
            when (sincronizacion.fase) {
                FaseFaena.BORRADOR -> "Borrador registrado"
                FaseFaena.BLOQUEADA -> "Bloqueo registrado por el servidor"
                FaseFaena.APROBADA -> "Cierre del prechequeo confirmado por el servidor"
                FaseFaena.EN_CURSO -> "Faena en curso"
                FaseFaena.FINALIZADA -> "Faena finalizada"
                FaseFaena.ARCHIVADA -> "Faena archivada"
            }
        )
    }
    sincronizacion?.mensaje?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}

@Composable
private fun SeccionDetalle(titulo: String, icono: ImageVector, contenido: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(titulo, style = MaterialTheme.typography.titleMedium)
            }
            contenido()
        }
    }
}

private fun Rol.etiqueta() = when (this) {
    Rol.BUZO -> "Buzo"
    Rol.SUPERVISOR -> "Supervisor"
    Rol.JEFE -> "Jefe de centro"
}

private fun Boolean?.etiquetaVigencia() = when (this) {
    true -> "Vigente"
    false -> "No vigente"
    null -> "Sin registrar"
}

private fun Number.medicion() = if (toDouble() == 0.0) "—" else toString()

private val formatoCaptura = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")
    .withZone(ZoneId.of("America/Santiago"))
