package cl.duoc.aquacheck.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.aquacheck.data.PreChequeoRepository
import cl.duoc.aquacheck.domain.Reglas
import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.NivelSalud
import cl.duoc.aquacheck.model.PreChequeo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class NuevoUiState(
    val rut: String = "",
    val centro: String = "",
    val buzo: String = "",
    val estados: List<Estado> = List(CHECKLIST.size) { Estado.PENDIENTE },
    val observaciones: String = "",
    val fotos: List<String> = emptyList(),
    val sistolica: String = "",
    val diastolica: String = "",
    val saturacion: String = "",
    val temperatura: String = "",
    val frecuenciaCardiaca: String = "",
    val glicemia: String = "",
    val alertas: Set<String> = emptySet(),
    val error: String? = null,
    val guardado: Boolean = false
) {
    val salud: NivelSalud?
        get() {
            val sis = sistolica.toIntOrNull() ?: return null
            val dia = diastolica.toIntOrNull() ?: return null
            val sat = saturacion.toIntOrNull() ?: return null
            val temp = temperatura.toDoubleOrNull() ?: return null
            val fc = frecuenciaCardiaca.toIntOrNull() ?: return null
            val glic = glicemia.toIntOrNull() ?: return null
            return Reglas.nivelSalud(sis, dia, sat, temp, fc, glic, alertas.size)
        }
}

class NuevoViewModel(
    private val repo: PreChequeoRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    private val _ui = MutableStateFlow(
        NuevoUiState(
            rut = savedState["rut"] ?: "",
            centro = savedState["centro"] ?: "",
            buzo = savedState["buzo"] ?: "",
            estados = savedState.get<List<String>>("estados")?.map { Estado.valueOf(it) } ?: List(CHECKLIST.size) { Estado.PENDIENTE },
            observaciones = savedState["observaciones"] ?: "",
            fotos = savedState["fotos"] ?: emptyList(),
            sistolica = savedState["sistolica"] ?: "",
            diastolica = savedState["diastolica"] ?: "",
            saturacion = savedState["saturacion"] ?: "",
            temperatura = savedState["temperatura"] ?: "",
            frecuenciaCardiaca = savedState["fc"] ?: "",
            glicemia = savedState["glicemia"] ?: "",
            alertas = savedState.get<List<String>>("alertas")?.toSet() ?: emptySet()
        )
    )
    val ui: StateFlow<NuevoUiState> = _ui.asStateFlow()

    fun actualizar(cambio: NuevoUiState.() -> NuevoUiState) {
        _ui.update { estadoActual ->
            val nuevo = estadoActual.cambio().copy(error = null)
            savedState["rut"] = nuevo.rut
            savedState["centro"] = nuevo.centro
            savedState["buzo"] = nuevo.buzo
            savedState["estados"] = nuevo.estados.map { it.name }
            savedState["observaciones"] = nuevo.observaciones
            savedState["fotos"] = nuevo.fotos
            savedState["sistolica"] = nuevo.sistolica
            savedState["diastolica"] = nuevo.diastolica
            savedState["saturacion"] = nuevo.saturacion
            savedState["temperatura"] = nuevo.temperatura
            savedState["fc"] = nuevo.frecuenciaCardiaca
            savedState["glicemia"] = nuevo.glicemia
            savedState["alertas"] = nuevo.alertas.toList()
            nuevo
        }
    }

    fun cambiarRut(nuevoRut: String) {
        val baseDeDatosBuzos = mapOf(
            "12345678-9" to "Juan Pérez",
            "19283746-5" to "Miguel Soto",
            "11111111-1" to "Carlos Gómez"
        )
        val nombreEncontrado = baseDeDatosBuzos[nuevoRut]
        if (nombreEncontrado != null) {
            actualizar { copy(rut = nuevoRut, buzo = nombreEncontrado) }
        } else {
            actualizar { copy(rut = nuevoRut) }
        }
    }

    fun guardar(supervisor: String) {
        val s = _ui.value
        val sis = s.sistolica.toIntOrNull()
        val dia = s.diastolica.toIntOrNull()
        val sat = s.saturacion.toIntOrNull()
        val temp = s.temperatura.toDoubleOrNull()
        val fc = s.frecuenciaCardiaca.toIntOrNull()
        val glic = s.glicemia.toIntOrNull()
        val hayObservacion = s.estados.any { it == Estado.NO_CUMPLE || it == Estado.OBSERVADO }

        val error = when {
            s.centro.isBlank() || s.buzo.isBlank() -> "Completa el centro y el buzo"
            Estado.PENDIENTE in s.estados -> "Evalúa todos los ítems del checklist"
            hayObservacion && s.observaciones.isBlank() -> "Escribe una observación que justifique"
            sis == null || dia == null || sat == null || temp == null || fc == null || glic == null -> "Completa todos los parámetros de salud"
            sat !in 50..100 || sis !in 70..250 || dia !in 40..150 -> "Valores de presión/saturación fuera de rango"
            else -> null
        }

        if (error != null || sis == null || dia == null || sat == null || temp == null || fc == null || glic == null) {
            _ui.update { it.copy(error = error) }
            return
        }

        val resultado = Reglas.resultado(s.estados, Reglas.nivelSalud(sis, dia, sat, temp, fc, glic, s.alertas.size))
        viewModelScope.launch {
            repo.guardar(
                PreChequeo(
                    centro = s.centro.trim(), buzo = s.buzo.trim(), supervisor = supervisor,
                    fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")),
                    estados = s.estados, observaciones = s.observaciones.trim(), fotos = s.fotos,
                    sistolica = sis, diastolica = dia, saturacion = sat,
                    temperatura = temp, frecuenciaCardiaca = fc, glicemia = glic,
                    alertasEncuesta = s.alertas.toList(), resultado = resultado
                )
            )
            savedState.keys().forEach { savedState.remove<Any>(it) }
            _ui.update { it.copy(guardado = true) }
        }
    }
}