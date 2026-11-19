package cl.duoc.aquacheck.weather

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal enum class ConsultaClima { INACTIVA, ACTUALIZANDO, DISPONIBLE, ERROR }

internal data class ClimaUi(
    val clima: ClimaCalbuco? = null,
    val consulta: ConsultaClima = ConsultaClima.INACTIVA
)

internal class ClimaViewModel(private val repository: ClimaRepository) : ViewModel() {
    private val consulta = MutableStateFlow(ConsultaClima.INACTIVA)
    private var actualizacion: Job? = null

    val estado = combine(repository.clima, consulta, ::ClimaUi)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClimaUi())

    fun actualizar() {
        if (actualizacion?.isActive == true) return
        actualizacion = viewModelScope.launch {
            consulta.value = ConsultaClima.ACTUALIZANDO
            try {
                repository.actualizar()
                consulta.value = ConsultaClima.DISPONIBLE
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                consulta.value = ConsultaClima.ERROR
            }
        }
    }

    companion object {
        fun fabrica(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass == ClimaViewModel::class.java)
                return ClimaViewModel(ClimaRepository.crear(context)) as T
            }
        }
    }
}
