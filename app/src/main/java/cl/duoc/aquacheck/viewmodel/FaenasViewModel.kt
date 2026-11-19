package cl.duoc.aquacheck.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.aquacheck.data.PreChequeoRepository
import cl.duoc.aquacheck.data.Sincronizacion
import cl.duoc.aquacheck.domain.MedicionesInmersion
import cl.duoc.aquacheck.domain.ReglasBitacora
import cl.duoc.aquacheck.model.Bitacora
import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.model.Usuario
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AlertaVisible(
    val preChequeoId: Int,
    val titulo: String,
    val descripcion: String,
    val responsable: String,
    val fecha: Long,
    val revisadaPor: String? = null,
    val revisionFecha: Long? = null,
    val postInmersion: Boolean = false
)

class FaenasViewModel(private val repo: PreChequeoRepository) : ViewModel() {
    val registros = repo.obtenerTodos().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val bitacoras = repo.obtenerBitacoras().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val sincronizaciones = repo.sincronizaciones()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList<Sincronizacion>())
    val conectividad = repo.conectividad.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val alertas = combine(registros, bitacoras, sincronizaciones) { preChequeos, bitacoras, sincronizaciones ->
        val estadoPorId = sincronizaciones.associateBy { it.preChequeoId }
        val alertasPre = preChequeos.flatMap { registro ->
            val motivos = (registro.motivos + estadoPorId[registro.id]?.motivosServidor.orEmpty()).distinct()
            motivos.map { motivo ->
                AlertaVisible(
                    registro.id,
                    if (registro.resultado == Resultado.OBSERVADO) "Prechequeo observado" else "Bloqueo de prechequeo",
                    "${registro.buzo} · $motivo",
                    registro.supervisor,
                    registro.fechaEpochMillis
                )
            }
        }
        val alertasPost = bitacoras.flatMap { bitacora ->
            val id = bitacora.preChequeoId.toIntOrNull() ?: return@flatMap emptyList()
            ReglasBitacora.alertas(bitacora).map { motivo ->
                AlertaVisible(
                    id, "Alerta post-inmersión", "${bitacora.buzo} · $motivo", bitacora.responsable,
                    bitacora.fechaEpochMillis, bitacora.revisadaPor, bitacora.revisionEpochMillis, true
                )
            }
        }
        (alertasPre + alertasPost).sortedByDescending { it.fecha }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje = _mensaje.asStateFlow()
    private val _procesando = MutableStateFlow(false)
    val procesando = _procesando.asStateFlow()

    fun aprobar(id: Int, usuario: Usuario) {
        if (usuario.rol != Rol.SUPERVISOR) return
        ejecutar {
            if (repo.aprobarPreChequeo(id, usuario.nombre)) {
                _mensaje.value = "Aprobación pendiente de confirmación del servidor."
            } else {
                _mensaje.value = "La aprobación requiere un prechequeo verde y sincronizado."
            }
        }
    }

    fun iniciar(id: Int, usuario: Usuario) {
        if (usuario.rol != Rol.SUPERVISOR) return
        ejecutar {
            if (repo.iniciarFaena(id, usuario.nombre)) {
                _mensaje.value = "Inicio pendiente de confirmación del servidor."
            } else {
                _mensaje.value = "El inicio requiere una aprobación sincronizada."
            }
        }
    }

    fun guardarBitacora(
        registro: PreChequeo,
        usuario: Usuario,
        mediciones: MedicionesInmersion,
        origen: String,
        observaciones: String
    ) {
        if (usuario.rol != Rol.SUPERVISOR) return
        ejecutar {
            repo.guardarBitacora(
                Bitacora(
                    registro.id.toString(), registro.faenaId, registro.buzo, System.currentTimeMillis(),
                    mediciones.profundidad, mediciones.tiempoFondo, mediciones.descenso, mediciones.ascenso,
                    origen, observaciones.trim(), usuario.nombre
                )
            )
            _mensaje.value = "Bitácora guardada en el teléfono."
        }
    }

    fun revisarAlertas(id: Int, usuario: Usuario) {
        if (usuario.rol != Rol.JEFE) return
        ejecutar {
            repo.revisarBitacora(id, usuario.nombre)
            _mensaje.value = "Revisión guardada en el teléfono."
        }
    }

    fun reintentar() = ejecutar {
        repo.reintentarSincronizacion()
        _mensaje.value = "Se programó un reintento de sincronización."
    }

    fun limpiarMensaje() {
        _mensaje.value = null
    }

    private fun ejecutar(accion: suspend () -> Unit) {
        if (!_procesando.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                accion()
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                _mensaje.value = "No se pudo guardar el cambio. Revisa el estado del registro e inténtalo otra vez."
            } finally {
                _procesando.value = false
            }
        }
    }
}
