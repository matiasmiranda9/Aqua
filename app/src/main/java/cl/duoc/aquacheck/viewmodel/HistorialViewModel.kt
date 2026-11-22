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
    val filtroEstado = MutableStateFlow<Resultado?>(null)

    val todosRegistros: StateFlow<List<PreChequeo>> = repo.obtenerTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val registros: StateFlow<List<PreChequeo>> = combine(
        todosRegistros, textoBusqueda, filtroEstado
    ) { lista, busqueda, filtro ->
        val consulta = busqueda.trim()
        lista.filter {
            val coincideTexto = listOf(it.buzo, it.centro, it.faenaId)
                .any { campo -> campo.contains(consulta, ignoreCase = true) }
            coincideTexto && (filtro == null || it.resultado == filtro)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun actualizarBusqueda(texto: String) {
        textoBusqueda.value = texto
    }

    fun actualizarFiltro(resultado: Resultado?) {
        filtroEstado.value = resultado
    }
}
