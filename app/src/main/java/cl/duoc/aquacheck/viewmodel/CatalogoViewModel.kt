package cl.duoc.aquacheck.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.aquacheck.data.CatalogoRepository
import cl.duoc.aquacheck.model.CatalogoSimulado
import cl.duoc.aquacheck.model.Rol
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

class CatalogoViewModel(private val repo: CatalogoRepository) : ViewModel() {
    val catalogo = repo.catalogo.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CatalogoSimulado)
    private val _desactualizado = MutableStateFlow(false)
    val desactualizado = _desactualizado.asStateFlow()

    suspend fun actualizar(rol: Rol) {
        try {
            repo.actualizar(rol)
            _desactualizado.value = false
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (_: Exception) {
            _desactualizado.value = true
        }
    }
}
