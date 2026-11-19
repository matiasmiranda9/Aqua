package cl.duoc.aquacheck.viewmodel

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.aquacheck.AquaCheckApp

private fun CreationExtras.aquaCheck() = this[APPLICATION_KEY] as AquaCheckApp

val Fabrica = viewModelFactory {
    initializer { HistorialViewModel(aquaCheck().repositorio) }
    initializer { NuevoViewModel(aquaCheck().repositorio, createSavedStateHandle()) }
    initializer { DetalleViewModel(createSavedStateHandle(), aquaCheck().repositorio) }
    initializer { SesionViewModel(aquaCheck().preferencias, aquaCheck().repositorio::actualizarDesdeServidor) }
}
