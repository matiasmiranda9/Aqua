package cl.duoc.aquacheck.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.aquacheck.data.PreChequeoRepository
import cl.duoc.aquacheck.data.importarFotoEvidencia
import cl.duoc.aquacheck.domain.DatosValidacion
import cl.duoc.aquacheck.domain.Descanso
import cl.duoc.aquacheck.domain.RangoProfundidad
import cl.duoc.aquacheck.domain.Reglas
import cl.duoc.aquacheck.domain.SignosSimulados
import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.EquipoEvidencia
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.EvidenciaEquipo
import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.model.Usuario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class FotoEquipoUi(
    val ruta: String,
    val fechaEpochMillis: Long,
    val rutaReferencia: String? = null,
    val observacion: String = ""
)

data class NuevoUiState(
    val faenaId: String = "",
    val centro: String = "",
    val buzoId: String = "",
    val buzo: String = "",
    val edad: Int? = null,
    val imc: String = "",
    val examenVigente: Boolean? = null,
    val puntajeCalbuco: String = "",
    val testEsfuerzoVigente: Boolean? = null,
    val encuestaRespondida: Boolean = false,
    val estados: List<Estado> = List(CHECKLIST.size) { Estado.PENDIENTE },
    val observaciones: String = "",
    val fotosEquipos: Map<EquipoEvidencia, FotoEquipoUi> = emptyMap(),
    val sistolica: String = "",
    val diastolica: String = "",
    val saturacion: String = "",
    val temperatura: String = "",
    val frecuenciaCardiaca: String = "",
    val glicemia: String = "",
    val alertas: Set<String> = emptySet(),
    val rangoProfundidad: RangoProfundidad? = null,
    val emergenciaId: String = "",
    val emergencia: String = "",
    val emergenciaListo: Boolean = false,
    val puertoCerrado: Boolean = false,
    val puertoOrigen: String = "",
    val bloqueosAsignacion: List<String> = emptyList(),
    val descansoRestanteMin: Long = 0,
    val error: String? = null,
    val guardando: Boolean = false,
    val procesandoFoto: Boolean = false,
    val idGuardado: Int? = null
) {
    val signos get() = SignosSimulados(
        sistolica.toIntOrNull(),
        diastolica.toIntOrNull(),
        saturacion.toIntOrNull(),
        temperatura.numeroDecimal(),
        frecuenciaCardiaca.toIntOrNull(),
        glicemia.toIntOrNull()
    )

    val evaluacion get() = Reglas.evaluar(
        DatosValidacion(
            faenaIdentificada = faenaId.isNotBlank() && centro.isNotBlank(),
            buzoIdentificado = buzoId.isNotBlank() && buzo.isNotBlank(),
            edad = edad,
            imc = imc.numeroDecimal(),
            examenVigente = examenVigente,
            puntajeCalbuco = puntajeCalbuco.toIntOrNull(),
            testEsfuerzoVigente = testEsfuerzoVigente,
            encuestaRespondida = encuestaRespondida,
            alertasEncuesta = alertas,
            signos = signos,
            estados = estados,
            equiposConFoto = fotosEquipos.keys,
            observaciones = observaciones,
            buzoId = buzoId,
            rangoProfundidad = rangoProfundidad,
            emergenciaId = emergenciaId,
            emergenciaListo = emergenciaListo,
            puertoCerrado = puertoCerrado,
            descansoRestanteMinutos = descansoRestanteMin,
            bloqueosAsignacion = bloqueosAsignacion
        )
    )
}

class NuevoViewModel(
    private val repo: PreChequeoRepository,
    private val savedState: SavedStateHandle,
    private val reloj: () -> Long = System::currentTimeMillis
) : ViewModel() {
    private val _ui = MutableStateFlow(recuperarFormulario())
    val ui = _ui.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val lineasBase = ui.map { it.centro }.distinctUntilChanged().flatMapLatest { centro ->
        if (centro.isBlank()) flowOf(emptyList()) else repo.lineasBase(centro)
    }.map { registros ->
        registros.asSequence()
            .flatMap { it.evidencias.asSequence() }
            .filter { it.ruta.isNotBlank() }
            .distinctBy { it.equipo }
            .associate { it.equipo to it.ruta }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun seleccionarFaena(
        faenaId: String,
        centro: String,
        buzoId: String,
        buzo: String,
        edad: Int,
        bloqueosAsignacion: List<String> = emptyList()
    ) {
        actualizar {
            copy(
                faenaId = faenaId, centro = centro, buzoId = buzoId, buzo = buzo, edad = edad,
                bloqueosAsignacion = bloqueosAsignacion
            )
        }
        cargarDescanso(buzo)
    }

    /** Aplica la regla de descanso de 24 h usando la última bitácora registrada del buzo. */
    private fun cargarDescanso(buzo: String) {
        viewModelScope.launch {
            val ultima = try {
                repo.ultimaInmersion(buzo)
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                null
            }
            val restante = Descanso.restanteMinutos(ultima, reloj())
            savedState["descansoMin"] = restante
            _ui.update { it.copy(descansoRestanteMin = restante) }
        }
    }

    fun actualizar(cambio: NuevoUiState.() -> NuevoUiState) {
        _ui.update { actual ->
            actual.cambio().copy(error = null).also(::conservarFormulario)
        }
    }

    fun guardarFoto(equipo: EquipoEvidencia, ruta: String) {
        actualizar {
            copy(
                fotosEquipos = fotosEquipos + (
                    equipo to FotoEquipoUi(ruta, reloj(), lineasBase.value[equipo])
                )
            )
        }
    }

    fun procesarFoto(contexto: Context, equipo: EquipoEvidencia, origen: Uri, eliminarOrigen: Boolean = false) {
        if (ui.value.procesandoFoto || ui.value.guardando) return
        val aplicacion = contexto.applicationContext
        val anterior = ui.value.fotosEquipos[equipo]?.ruta
        _ui.update { it.copy(procesandoFoto = true, error = null) }
        viewModelScope.launch {
            try {
                val uri = withContext(Dispatchers.IO) {
                    try {
                        importarFotoEvidencia(aplicacion, origen)
                    } finally {
                        if (eliminarOrigen) aplicacion.contentResolver.delete(origen, null, null)
                    }
                }
                guardarFoto(equipo, uri.toString())
                withContext(Dispatchers.IO) {
                    anterior?.let { aplicacion.contentResolver.delete(Uri.parse(it), null, null) }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                registrarError("No se pudo guardar la fotografía. Intenta tomarla o adjuntarla otra vez.")
            } finally {
                _ui.update { it.copy(procesandoFoto = false) }
            }
        }
    }

    fun borrarFoto(contexto: Context, equipo: EquipoEvidencia) {
        val ruta = ui.value.fotosEquipos[equipo]?.ruta ?: return
        actualizar { copy(fotosEquipos = fotosEquipos - equipo) }
        val aplicacion = contexto.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { aplicacion.contentResolver.delete(Uri.parse(ruta), null, null) }
        }
    }

    fun guardarComparacion(equipo: EquipoEvidencia, observacion: String) {
        val foto = ui.value.fotosEquipos[equipo] ?: return
        actualizar {
            copy(fotosEquipos = fotosEquipos + (equipo to foto.copy(observacion = observacion)))
        }
    }

    fun cambiarEstado(indice: Int, estado: Estado) {
        if (indice !in CHECKLIST.indices) return
        actualizar {
            copy(estados = estados.toMutableList().apply { this[indice] = estado })
        }
    }

    fun registrarError(mensaje: String) {
        _ui.update { it.copy(error = mensaje) }
    }

    fun guardar(usuario: Usuario, cerrar: Boolean = false) {
        val datos = ui.value
        if (datos.guardando || datos.procesandoFoto || datos.idGuardado != null) return
        val evaluacion = datos.evaluacion
        val error = when {
            usuario.nombre.isBlank() || usuario.rol == Rol.JEFE -> "Este perfil solo puede consultar registros."
            cerrar && usuario.rol != Rol.SUPERVISOR -> "El supervisor debe solicitar el cierre."
            datos.faenaId.isBlank() || datos.centro.isBlank() ||
                datos.buzoId.isBlank() || datos.buzo.isBlank() -> "Selecciona la faena y el buzo desde el catálogo."
            cerrar && !evaluacion.permiteCierre -> "Resuelve las alertas antes de solicitar el cierre."
            else -> null
        }
        if (error != null) {
            registrarError(error)
            return
        }
        _ui.update { it.copy(guardando = true, error = null) }
        val fecha = reloj()
        val signos = datos.signos
        val evidencias = CHECKLIST.mapIndexedNotNull { indice, item ->
            val equipo = item.evidencia ?: return@mapIndexedNotNull null
            val foto = datos.fotosEquipos[equipo] ?: return@mapIndexedNotNull null
            EvidenciaEquipo(
                equipo = equipo,
                ruta = foto.ruta,
                fechaEpochMillis = foto.fechaEpochMillis,
                responsable = usuario.nombre,
                estado = datos.estados[indice],
                rutaReferencia = foto.rutaReferencia ?: lineasBase.value[equipo],
                observacion = foto.observacion.trim()
            )
        }
        val preChequeo = PreChequeo(
            centro = datos.centro,
            buzo = datos.buzo,
            supervisor = usuario.nombre,
            fecha = formatoFecha.format(Instant.ofEpochMilli(fecha)),
            estados = datos.estados,
            observaciones = datos.observaciones.trim(),
            fotos = evidencias.map { it.ruta },
            sistolica = signos.sistolica ?: 0,
            diastolica = signos.diastolica ?: 0,
            saturacion = signos.saturacion ?: 0,
            temperatura = signos.temperatura ?: 0.0,
            frecuenciaCardiaca = signos.frecuenciaCardiaca ?: 0,
            glicemia = signos.glicemia ?: 0,
            alertasEncuesta = datos.alertas.toList(),
            resultado = evaluacion.resultado,
            faenaId = datos.faenaId,
            buzoId = datos.buzoId,
            edad = datos.edad,
            imc = datos.imc.numeroDecimal(),
            examenVigente = datos.examenVigente,
            puntajeCalbuco = datos.puntajeCalbuco.toIntOrNull(),
            testEsfuerzoVigente = datos.testEsfuerzoVigente,
            encuestaRespondida = datos.encuestaRespondida,
            fechaEpochMillis = fecha,
            motivos = evaluacion.motivos,
            evidencias = evidencias,
            cerrado = cerrar,
            rolResponsable = usuario.rol,
            rangoProfundidad = datos.rangoProfundidad?.name.orEmpty(),
            emergenciaId = datos.emergenciaId,
            emergencia = datos.emergencia,
            emergenciaListo = datos.emergenciaListo,
            puertoCerrado = datos.puertoCerrado,
            puertoOrigen = datos.puertoOrigen
        )
        viewModelScope.launch {
            try {
                val id = repo.guardar(preChequeo)
                savedState["idGuardado"] = id
                _ui.update { it.copy(guardando = false, idGuardado = id) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _ui.update { it.copy(guardando = false, error = "No se pudo guardar el registro. Reintenta.") }
            }
        }
    }

    private fun recuperarFormulario() = NuevoUiState(
        faenaId = savedState["faenaId"] ?: "",
        centro = savedState["centro"] ?: "",
        buzoId = savedState["buzoId"] ?: "",
        buzo = savedState["buzo"] ?: "",
        edad = savedState["edad"],
        imc = savedState["imc"] ?: "",
        examenVigente = savedState["examenVigente"],
        puntajeCalbuco = savedState["puntajeCalbuco"] ?: "",
        testEsfuerzoVigente = savedState["testEsfuerzoVigente"],
        encuestaRespondida = savedState["encuestaRespondida"] ?: false,
        estados = CHECKLIST.indices.map { i ->
            savedState.get<ArrayList<String>>("estados")?.getOrNull(i)?.let(Estado::valueOf) ?: Estado.PENDIENTE
        },
        observaciones = savedState["observaciones"] ?: "",
        fotosEquipos = EquipoEvidencia.entries.mapNotNull { equipo ->
            val ruta = savedState.get<String>("${equipo.name}.ruta") ?: return@mapNotNull null
            val fecha = savedState.get<Long>("${equipo.name}.fecha") ?: return@mapNotNull null
            equipo to FotoEquipoUi(
                ruta = ruta,
                fechaEpochMillis = fecha,
                rutaReferencia = savedState["${equipo.name}.referencia"],
                observacion = savedState["${equipo.name}.observacion"] ?: ""
            )
        }.toMap(),
        sistolica = savedState["sistolica"] ?: "",
        diastolica = savedState["diastolica"] ?: "",
        saturacion = savedState["saturacion"] ?: "",
        temperatura = savedState["temperatura"] ?: "",
        frecuenciaCardiaca = savedState["fc"] ?: "",
        glicemia = savedState["glicemia"] ?: "",
        alertas = savedState.get<ArrayList<String>>("alertas")?.toSet().orEmpty(),
        rangoProfundidad = RangoProfundidad.desdeNombre(savedState["rango"]),
        emergenciaId = savedState["emergenciaId"] ?: "",
        emergencia = savedState["emergencia"] ?: "",
        emergenciaListo = savedState["emergenciaListo"] ?: false,
        puertoCerrado = savedState["puertoCerrado"] ?: false,
        puertoOrigen = savedState["puertoOrigen"] ?: "",
        bloqueosAsignacion = savedState.get<ArrayList<String>>("bloqueosAsignacion").orEmpty(),
        descansoRestanteMin = savedState["descansoMin"] ?: 0L,
        idGuardado = savedState["idGuardado"]
    )

    private fun conservarFormulario(datos: NuevoUiState) {
        savedState["faenaId"] = datos.faenaId
        savedState["centro"] = datos.centro
        savedState["buzoId"] = datos.buzoId
        savedState["buzo"] = datos.buzo
        savedState["edad"] = datos.edad
        savedState["imc"] = datos.imc
        savedState["examenVigente"] = datos.examenVigente
        savedState["puntajeCalbuco"] = datos.puntajeCalbuco
        savedState["testEsfuerzoVigente"] = datos.testEsfuerzoVigente
        savedState["encuestaRespondida"] = datos.encuestaRespondida
        savedState["estados"] = ArrayList(datos.estados.map(Estado::name))
        savedState["observaciones"] = datos.observaciones
        savedState["sistolica"] = datos.sistolica
        savedState["diastolica"] = datos.diastolica
        savedState["saturacion"] = datos.saturacion
        savedState["temperatura"] = datos.temperatura
        savedState["fc"] = datos.frecuenciaCardiaca
        savedState["glicemia"] = datos.glicemia
        savedState["alertas"] = ArrayList(datos.alertas)
        savedState["rango"] = datos.rangoProfundidad?.name
        savedState["emergenciaId"] = datos.emergenciaId
        savedState["emergencia"] = datos.emergencia
        savedState["emergenciaListo"] = datos.emergenciaListo
        savedState["puertoCerrado"] = datos.puertoCerrado
        savedState["puertoOrigen"] = datos.puertoOrigen
        savedState["bloqueosAsignacion"] = ArrayList(datos.bloqueosAsignacion)
        EquipoEvidencia.entries.forEach { equipo ->
            val foto = datos.fotosEquipos[equipo]
            savedState["${equipo.name}.ruta"] = foto?.ruta
            savedState["${equipo.name}.fecha"] = foto?.fechaEpochMillis
            savedState["${equipo.name}.referencia"] = foto?.rutaReferencia
            savedState["${equipo.name}.observacion"] = foto?.observacion
        }
    }
}

private val formatoFecha = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")
    .withZone(ZoneId.of("America/Santiago"))

private fun String.numeroDecimal(): Double? = replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
