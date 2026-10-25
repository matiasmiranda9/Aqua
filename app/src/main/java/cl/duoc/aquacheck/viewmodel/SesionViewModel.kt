package cl.duoc.aquacheck.viewmodel

import androidx.lifecycle.ViewModel
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SesionViewModel : ViewModel() {

    // Variables para los campos de texto que la UI ahora requiere
    private val _rut = MutableStateFlow("")
    val rut: StateFlow<String> = _rut.asStateFlow()

    private val _clave = MutableStateFlow("")
    val clave: StateFlow<String> = _clave.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // Usuario activo para la navegación
    private val _usuario = MutableStateFlow<Usuario?>(null)
    val usuario: StateFlow<Usuario?> = _usuario.asStateFlow()

    fun cambiarRut(nuevo: String) {
        _rut.value = nuevo
        _error.value = null
    }

    fun cambiarClave(nuevo: String) {
        _clave.value = nuevo
        _error.value = null
    }

    fun entrar(): Boolean {
        val u = _rut.value.trim().lowercase()
        val c = _clave.value.trim()

        // Lógica estática para el MVP
        if (u == "supervisor" && c == "1234") {
            _usuario.value = Usuario(nombre = "Juan Pérez", rol = Rol.SUPERVISOR)
            return true
        }
        if (u == "jefe" && c == "1234") {
            _usuario.value = Usuario(nombre = "Carlos Gómez", rol = Rol.JEFE)
            return true
        }

        _error.value = "Usuario o contraseña incorrectos"
        return false
    }

    fun salir() {
        _usuario.value = null
        _rut.value = ""
        _clave.value = ""
        _error.value = null
    }
}