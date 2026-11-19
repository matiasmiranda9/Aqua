package cl.duoc.aquacheck.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.aquacheck.data.PreferenciasSesion
import cl.duoc.aquacheck.data.sync.AquaApiFactory
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.Locale

class SesionViewModel(
    private val preferencias: PreferenciasSesion,
    private val sincronizar: () -> Unit
) : ViewModel() {
    private val _rut = MutableStateFlow("")
    val rut = _rut.asStateFlow()

    private val _clave = MutableStateFlow("")
    val clave = _clave.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario = _usuario.asStateFlow()

    private val _restaurando = MutableStateFlow(true)
    val restaurando = _restaurando.asStateFlow()

    init {
        viewModelScope.launch {
            _usuario.value = preferencias.usuario.first()
            _restaurando.value = false
        }
    }

    fun cambiarRut(nuevo: String) {
        _rut.value = nuevo
        _error.value = null
    }

    fun cambiarClave(nuevo: String) {
        _clave.value = nuevo
        _error.value = null
    }

    fun entrar(): Boolean {
        val usuario = when (_rut.value.trim().lowercase(Locale.ROOT)) {
            "buzo" -> Usuario("Miguel Soto", Rol.BUZO)
            "supervisor" -> Usuario("Juan Pérez", Rol.SUPERVISOR)
            "jefe" -> Usuario("Carlos Gómez", Rol.JEFE)
            else -> null
        }
        if (usuario == null || _clave.value.trim() != AquaApiFactory.PIN_DEMO) {
            _error.value = "Usuario o contraseña incorrectos"
            return false
        }
        _usuario.value = usuario
        _clave.value = ""
        _error.value = null
        persistir(usuario)
        return true
    }

    fun salir() {
        _usuario.value = null
        _rut.value = ""
        _clave.value = ""
        _error.value = null
        persistir(null)
    }

    private fun persistir(usuario: Usuario?) {
        viewModelScope.launch {
            try {
                preferencias.guardar(usuario)
                if (usuario != null) sincronizar()
            } catch (_: IOException) {
                _error.value = "No se pudo guardar la sesión en este dispositivo"
            }
        }
    }
}
