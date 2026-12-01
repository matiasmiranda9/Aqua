package cl.duoc.aquacheck.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.data.observarConectividad
import cl.duoc.aquacheck.domain.Descanso
import cl.duoc.aquacheck.domain.Evaluacion
import cl.duoc.aquacheck.domain.RangoProfundidad
import cl.duoc.aquacheck.domain.SugerenciaPuerto
import cl.duoc.aquacheck.model.FichaBuzo
import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.EquipoEvidencia
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.PREGUNTAS_SALUD
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.model.Usuario
import cl.duoc.aquacheck.ui.components.Campo
import cl.duoc.aquacheck.ui.components.CompararFotos
import cl.duoc.aquacheck.ui.components.ItemChecklist
import cl.duoc.aquacheck.ui.components.SemaforoResultado
import cl.duoc.aquacheck.data.crearFotoEvidencia
import cl.duoc.aquacheck.viewmodel.NuevoUiState
import cl.duoc.aquacheck.viewmodel.NuevoViewModel

private const val ORIGEN_CLIMA = "Clima Open-Meteo (simulación)"
private const val ORIGEN_MANUAL = "Registro manual del supervisor"

@Composable
private fun SeccionExpandible(
    titulo: String,
    icono: ImageVector,
    expandidoInicial: Boolean = false,
    contenido: @Composable () -> Unit
) {
    var expandido by rememberSaveable { mutableStateOf(expandidoInicial) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { expandido = !expandido }.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(titulo, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Icon(
                if (expandido) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expandido) "Contraer $titulo" else "Expandir $titulo",
                tint = MaterialTheme.colorScheme.primary
            )
        }
        AnimatedVisibility(visible = expandido) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            ) {
                contenido()
            }
        }
    }
}

@Composable
fun NuevoScreen(
    vm: NuevoViewModel,
    usuario: Usuario,
    onGuardado: ((Int) -> Unit)? = null,
    buzosEmergencia: List<FichaBuzo> = emptyList(),
    sugerenciaPuerto: SugerenciaPuerto? = null,
    onVolver: () -> Unit
) {
    val ui by vm.ui.collectAsState()
    val referencias by vm.lineasBase.collectAsState()
    val contexto = LocalContext.current
    val enLinea by remember(contexto) { observarConectividad(contexto.applicationContext) }.collectAsState(initial = true)
    var equipoSeleccionado by rememberSaveable { mutableStateOf<String?>(null) }
    var capturaTemporal by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(sugerenciaPuerto, ui.puertoOrigen) {
        if (sugerenciaPuerto != null && ui.puertoOrigen.isBlank()) {
            vm.actualizar { copy(puertoCerrado = sugerenciaPuerto.cerrado, puertoOrigen = ORIGEN_CLIMA) }
        }
    }

    LaunchedEffect(ui.idGuardado) {
        ui.idGuardado?.let { id -> if (onGuardado == null) onVolver() else onGuardado(id) }
    }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val equipo = equipoSeleccionado?.let(EquipoEvidencia::valueOf)
        equipoSeleccionado = null
        if (uri != null && equipo != null) vm.procesarFoto(contexto, equipo, uri)
    }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { exito ->
        val equipo = equipoSeleccionado?.let(EquipoEvidencia::valueOf)
        val uri = capturaTemporal?.let(Uri::parse)
        capturaTemporal = null
        equipoSeleccionado = null
        if (exito && equipo != null && uri != null) {
            vm.procesarFoto(contexto, equipo, uri, eliminarOrigen = true)
        } else {
            uri?.let { contexto.contentResolver.delete(it, null, null) }
        }
    }

    FormularioPreChequeo(
        ui = ui,
        usuario = usuario,
        referencias = referencias,
        enLinea = enLinea,
        buzosEmergencia = buzosEmergencia,
        sugerenciaPuerto = sugerenciaPuerto,
        onVolver = onVolver,
        actualizar = vm::actualizar,
        cambiarEstado = vm::cambiarEstado,
        guardar = { cerrar -> vm.guardar(usuario, cerrar) },
        seleccionarFoto = { equipo ->
            equipoSeleccionado = equipo.name
            galeria.launch(arrayOf("image/*"))
        },
        tomarFoto = { equipo ->
            try {
                val (_, uri) = crearFotoEvidencia(contexto)
                equipoSeleccionado = equipo.name
                capturaTemporal = uri.toString()
                camara.launch(uri)
            } catch (_: Exception) {
                capturaTemporal?.let(Uri::parse)?.let { contexto.contentResolver.delete(it, null, null) }
                equipoSeleccionado = null
                capturaTemporal = null
                vm.registrarError("No se pudo abrir la cámara. Puedes adjuntar una imagen.")
            }
        },
        quitarFoto = { vm.borrarFoto(contexto, it) },
        comparar = vm::guardarComparacion
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun FormularioPreChequeo(
    ui: NuevoUiState,
    usuario: Usuario,
    referencias: Map<EquipoEvidencia, String> = emptyMap(),
    enLinea: Boolean = true,
    buzosEmergencia: List<FichaBuzo> = emptyList(),
    sugerenciaPuerto: SugerenciaPuerto? = null,
    onVolver: () -> Unit = {},
    actualizar: (NuevoUiState.() -> NuevoUiState) -> Unit,
    cambiarEstado: (Int, Estado) -> Unit,
    guardar: (Boolean) -> Unit,
    seleccionarFoto: (EquipoEvidencia) -> Unit = {},
    tomarFoto: (EquipoEvidencia) -> Unit = {},
    quitarFoto: (EquipoEvidencia) -> Unit = {},
    comparar: (EquipoEvidencia, String) -> Unit = { _, _ -> }
) {
    val evaluacion = remember(ui) { ui.evaluacion }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Prechequeo de faena") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            AccionesPreChequeo(
                ui,
                usuario.rol,
                evaluacion,
                guardar
            )
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!enLinea) Text("Modo offline · Los registros se guardan en este equipo.")
            PanelEvaluacion(evaluacion)
            SeccionExpandible("Ficha de la faena", Icons.Default.Place, expandidoInicial = true) {
                Text(ui.centro.ifBlank { "Centro por seleccionar" }, style = MaterialTheme.typography.titleSmall)
                Text("Faena · ${ui.faenaId.ifBlank { "Sin seleccionar" }}")
                Text("Buzo · ${ui.buzo.ifBlank { "Sin seleccionar" }}${ui.edad?.let { " · $it años" }.orEmpty()}")
                Text("Responsable del registro · ${usuario.nombre}")
                Text("Datos ficticios para una simulación académica.", style = MaterialTheme.typography.bodySmall)
            }

            SeccionExpandible("Profundidad, emergencia y puerto", Icons.Default.Anchor, expandidoInicial = true) {
                Text("Rango de profundidad", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RangoProfundidad.entries.forEach { rango ->
                        FilterChip(
                            selected = ui.rangoProfundidad == rango,
                            onClick = { actualizar { copy(rangoProfundidad = rango) } },
                            label = { Text(rango.texto) },
                            modifier = Modifier.testTag("rango-${rango.name}")
                        )
                    }
                }
                if (ui.rangoProfundidad?.exigeEvidenciaSeguridad == true) {
                    Text(
                        "Inmersión sobre ${RangoProfundidad.UMBRAL_EVIDENCIA_METROS} m: la foto de la maleta de " +
                            "suministro de aire es obligatoria para cerrar la faena.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                HorizontalDivider()
                Text("Buzo de emergencia (distinto del principal)", style = MaterialTheme.typography.titleSmall)
                val candidatos = buzosEmergencia.filter { it.id != ui.buzoId }
                if (candidatos.isEmpty()) Text("No hay otro buzo disponible en el catálogo.", style = MaterialTheme.typography.bodySmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    candidatos.forEach { candidato ->
                        FilterChip(
                            selected = ui.emergenciaId == candidato.id,
                            onClick = { actualizar { copy(emergenciaId = candidato.id, emergencia = candidato.nombre) } },
                            label = { Text(candidato.nombre) },
                            modifier = Modifier.testTag("emergencia-${candidato.id}")
                        )
                    }
                }
                OpcionEncuesta("Disponible y con su equipo completo", ui.emergenciaListo) { marcado ->
                    actualizar { copy(emergenciaListo = marcado) }
                }
                HorizontalDivider()
                Text("Capitanía de Puerto (estado simulado)", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !ui.puertoCerrado,
                        onClick = { actualizar { copy(puertoCerrado = false, puertoOrigen = ORIGEN_MANUAL) } },
                        label = { Text("Abierto") },
                        modifier = Modifier.testTag("puerto-abierto")
                    )
                    FilterChip(
                        selected = ui.puertoCerrado,
                        onClick = { actualizar { copy(puertoCerrado = true, puertoOrigen = ORIGEN_MANUAL) } },
                        label = { Text("Cerrado por mal clima") },
                        modifier = Modifier.testTag("puerto-cerrado")
                    )
                }
                sugerenciaPuerto?.let { Text(it.detalle, style = MaterialTheme.typography.bodySmall) }
                Text(
                    if (ui.puertoOrigen.isBlank()) "Sin consulta externa: se asume abierto."
                    else "Origen del estado: ${ui.puertoOrigen}",
                    style = MaterialTheme.typography.bodySmall
                )
                HorizontalDivider()
                if (ui.descansoRestanteMin > 0) {
                    Text(
                        "Descanso de ${Descanso.HORAS} h: el buzo podrá volver en ${Descanso.texto(ui.descansoRestanteMin)}.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text("Descanso de ${Descanso.HORAS} h cumplido.", style = MaterialTheme.typography.bodySmall)
                }
                ui.bloqueosAsignacion.forEach {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }

            SeccionExpandible("Checklist de seguridad", Icons.Default.Checklist) {
                val cumplidos = ui.estados.count { it == Estado.CUMPLE }
                Text(
                    "$cumplidos de ${CHECKLIST.size} controles en «Cumple»",
                    style = MaterialTheme.typography.labelLarge
                )
                Button(
                    onClick = { CHECKLIST.indices.forEach { cambiarEstado(it, Estado.CUMPLE) } },
                    modifier = Modifier.fillMaxWidth().testTag("marcar-todo-cumple")
                ) { Text("Marcar todo como Cumple") }
                Text(
                    "Revisa físicamente cada equipo y cambia con ✖ lo que no cumpla.",
                    style = MaterialTheme.typography.bodySmall
                )
                CHECKLIST.forEachIndexed { indice, item ->
                    ItemChecklist(item, ui.estados[indice], { cambiarEstado(indice, it) }, indice)
                }
                Campo(ui.observaciones, { valor -> actualizar { copy(observaciones = valor) } }, "Observaciones del checklist")
            }

            SeccionExpandible("Ficha preventiva del buzo", Icons.Default.HealthAndSafety) {
                CampoDecimal(ui.imc, { valor -> actualizar { copy(imc = valor) } }, "IMC simulado")
                Campo(
                    ui.puntajeCalbuco,
                    { valor -> actualizar { copy(puntajeCalbuco = valor) } },
                    "Puntaje Escuela de Calbuco (0–100)",
                    numero = true
                )
                OpcionVigencia("Examen preocupacional", ui.examenVigente) { valor ->
                    actualizar { copy(examenVigente = valor) }
                }
                OpcionVigencia("Test de esfuerzo", ui.testEsfuerzoVigente) { valor ->
                    actualizar { copy(testEsfuerzoVigente = valor) }
                }
                Text("Se exige test vigente cuando la ficha supera los 45 años.", style = MaterialTheme.typography.bodySmall)
            }

            SeccionExpandible("Parámetros simulados", Icons.Default.LocalHospital) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Campo(ui.sistolica, { valor -> actualizar { copy(sistolica = valor) } }, "Sistólica", Modifier.weight(1f), numero = true)
                    Campo(ui.diastolica, { valor -> actualizar { copy(diastolica = valor) } }, "Diastólica", Modifier.weight(1f), numero = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Campo(ui.frecuenciaCardiaca, { valor -> actualizar { copy(frecuenciaCardiaca = valor) } }, "Pulso (lpm)", Modifier.weight(1f), numero = true)
                    Campo(ui.saturacion, { valor -> actualizar { copy(saturacion = valor) } }, "Oxígeno (%)", Modifier.weight(1f), numero = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CampoDecimal(ui.temperatura, { valor -> actualizar { copy(temperatura = valor) } }, "Temperatura (°C)", Modifier.weight(1f))
                    Campo(ui.glicemia, { valor -> actualizar { copy(glicemia = valor) } }, "Glicemia", Modifier.weight(1f), numero = true)
                }
            }

            SeccionExpandible("Encuesta preventiva", Icons.AutoMirrored.Filled.Assignment) {
                Text("Marca las respuestas afirmativas y confirma al terminar.")
                PREGUNTAS_SALUD.forEach { pregunta ->
                    OpcionEncuesta(pregunta, pregunta in ui.alertas) { marcado ->
                        actualizar {
                            copy(
                                alertas = if (marcado) alertas + pregunta else alertas - pregunta,
                                encuestaRespondida = false
                            )
                        }
                    }
                }
                OpcionEncuesta("Confirmo que respondí las tres preguntas", ui.encuestaRespondida) { marcado ->
                    actualizar { copy(encuestaRespondida = marcado) }
                }
            }

            SeccionExpandible("Evidencias críticas", Icons.Default.PhotoCamera) {
                EquipoEvidencia.entries.forEachIndexed { indice, equipo ->
                    if (indice > 0) HorizontalDivider()
                    val foto = ui.fotosEquipos[equipo]
                    val referencia = foto?.rutaReferencia ?: referencias[equipo]
                    Text(equipo.texto, style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (foto != null) "Evidencia guardada en este dispositivo" else "Falta fotografía obligatoria",
                        color = if (foto != null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                    )
                    CompararFotos(foto?.ruta, referencia, equipo.texto)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { seleccionarFoto(equipo) }, enabled = !ui.procesandoFoto) { Text("Adjuntar") }
                        OutlinedButton(onClick = { tomarFoto(equipo) }, enabled = !ui.procesandoFoto) { Text("Tomar foto") }
                    }
                    if (foto != null) {
                        if (referencia != null) {
                            Campo(foto.observacion, { comparar(equipo, it) }, "Cambios respecto de la inspección anterior")
                        } else {
                            Text("Primera evidencia disponible para este equipo en el centro.", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { quitarFoto(equipo) }, enabled = !ui.procesandoFoto) { Text("Quitar foto") }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelEvaluacion(evaluacion: Evaluacion) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Semáforo de seguridad", style = MaterialTheme.typography.titleMedium)
            SemaforoResultado(evaluacion.resultado)
            Text(
                when (evaluacion.resultado) {
                    Resultado.CUMPLE -> "El supervisor puede solicitar el cierre. La confirmación llega al sincronizar."
                    Resultado.OBSERVADO -> "Hay condiciones pendientes de revisión."
                    Resultado.REQUIERE_REVISION -> "No se puede cerrar la faena."
                }
            )
            if (evaluacion.motivos.isNotEmpty()) {
                SeccionExpandible("Motivos y alertas (${evaluacion.motivos.size})", Icons.Default.Warning) {
                    evaluacion.bloqueos.forEach {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                    }
                    evaluacion.observaciones.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
    }
}

@Composable
private fun AccionesPreChequeo(
    ui: NuevoUiState,
    rol: Rol,
    evaluacion: Evaluacion,
    guardar: (Boolean) -> Unit
) {
    val disponible = !ui.guardando && !ui.procesandoFoto && ui.faenaId.isNotBlank() && ui.buzoId.isNotBlank()
    Surface(tonalElevation = 4.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            ui.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
            }
            if (ui.procesandoFoto) Text("Preparando la evidencia…", Modifier.padding(bottom = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (rol != Rol.JEFE) {
                    OutlinedButton(
                        onClick = { guardar(false) },
                        enabled = disponible,
                        modifier = Modifier.weight(1f).testTag("guardar-registro")
                    ) { Text(if (ui.guardando) "Guardando…" else "Guardar registro") }
                }
                if (rol == Rol.SUPERVISOR) {
                    Button(
                        onClick = { guardar(true) },
                        enabled = disponible && evaluacion.permiteCierre,
                        modifier = Modifier.weight(1f).testTag("cerrar-prechequeo")
                    ) { Text("Solicitar cierre") }
                }
            }
        }
    }
}

@Composable
private fun OpcionVigencia(texto: String, vigente: Boolean?, onElegir: (Boolean) -> Unit) {
    Column {
        Text(texto, style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = vigente == true, onClick = { onElegir(true) }, label = { Text("Vigente") })
            FilterChip(selected = vigente == false, onClick = { onElegir(false) }, label = { Text("No vigente") })
        }
    }
}

@Composable
private fun OpcionEncuesta(texto: String, marcado: Boolean, onCambiar: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onCambiar(!marcado) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = marcado, onCheckedChange = onCambiar)
        Text(texto)
    }
}

@Composable
private fun CampoDecimal(
    valor: String,
    onCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier.fillMaxWidth()
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambiar,
        label = { Text(etiqueta) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = modifier
    )
}
