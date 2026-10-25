package cl.duoc.aquacheck.viewmodel

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.aquacheck.AquaCheckApp

// Obtiene el repositorio desde la Application (APPLICATION_KEY la entrega Android)
private fun CreationExtras.repositorio() = (this[APPLICATION_KEY] as AquaCheckApp).repositorio

// Le enseña a Android cómo construir los ViewModels que necesitan el repositorio.
// En las pantallas se usa así: viewModel(factory = Fabrica)
val Fabrica = viewModelFactory {
    initializer { HistorialViewModel(repositorio()) }
    initializer { NuevoViewModel(repositorio(), createSavedStateHandle()) }
    initializer { DetalleViewModel(createSavedStateHandle(), repositorio()) }
}