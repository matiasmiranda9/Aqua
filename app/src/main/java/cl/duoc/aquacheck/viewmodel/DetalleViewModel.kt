package cl.duoc.aquacheck.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.aquacheck.data.PreChequeoRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn

class DetalleViewModel(handle: SavedStateHandle, repo: PreChequeoRepository) : ViewModel() {
    private val id: Int = checkNotNull(handle["id"])
    val registro = repo.porId(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val sincronizacion = repo.sincronizacion(id)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
