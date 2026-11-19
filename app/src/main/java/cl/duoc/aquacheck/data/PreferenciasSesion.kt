package cl.duoc.aquacheck.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.model.Usuario
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.aquaPreferences by preferencesDataStore("aquacheck_preferencias")

class PreferenciasSesion(context: Context) {
    private val preferences = context.applicationContext.aquaPreferences
    private val usuarioKey = stringPreferencesKey("usuario_demo")
    private val rolKey = stringPreferencesKey("rol_demo")

    val usuario = preferences.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }.map { data ->
        val nombre = data[usuarioKey]
        val rol = data[rolKey]?.let { value -> Rol.entries.firstOrNull { it.name == value } }
        if (nombre == null || rol == null) null else Usuario(nombre, rol)
    }

    suspend fun guardar(usuario: Usuario?) {
        preferences.edit { data ->
            if (usuario == null) {
                data.remove(usuarioKey)
                data.remove(rolKey)
            } else {
                data[usuarioKey] = usuario.nombre
                data[rolKey] = usuario.rol.name
            }
        }
    }
}
