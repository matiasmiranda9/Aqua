package cl.duoc.aquacheck.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.aquacheck.data.PreChequeoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

// Carga un solo pre-chequeo. El id llega como argumento de navegación ("detalle/{id}")
// y Android lo entrega a través de SavedStateHandle.
class DetalleViewModel(handle: SavedStateHandle, repo: PreChequeoRepository) : ViewModel() {
    private val id: Int = checkNotNull(handle["id"])
    val registro = repo.porId(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}