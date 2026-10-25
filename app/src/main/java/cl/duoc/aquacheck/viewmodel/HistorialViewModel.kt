package cl.duoc.aquacheck.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.aquacheck.data.PreChequeoRepository
import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.Resultado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class HistorialViewModel(repo: PreChequeoRepository) : ViewModel() {

    val textoBusqueda = MutableStateFlow("")
    val filtroEstado = MutableStateFlow<Resultado?>(null) // null significa "Todos"

    // Combina la base de datos con los filtros actuales en tiempo real
    val registros: StateFlow<List<PreChequeo>> = combine(
        repo.obtenerTodos(),
        textoBusqueda,
        filtroEstado
    ) { lista, busqueda, filtro ->
        lista.filter {
            val coincideTexto = it.buzo.contains(busqueda, ignoreCase = true) || it.centro.contains(busqueda, ignoreCase = true)
            val coincideEstado = filtro == null || it.resultado == filtro
            coincideTexto && coincideEstado
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun actualizarBusqueda(texto: String) {
        textoBusqueda.value = texto
    }

    fun actualizarFiltro(resultado: Resultado?) {
        filtroEstado.value = resultado
    }
}