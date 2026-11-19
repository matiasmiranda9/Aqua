package cl.duoc.aquacheck

import androidx.lifecycle.SavedStateHandle
import cl.duoc.aquacheck.data.CatalogoRepository
import cl.duoc.aquacheck.data.PreChequeoRepository
import cl.duoc.aquacheck.data.Sincronizacion
import cl.duoc.aquacheck.model.CatalogoSimulado
import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.viewmodel.CatalogoViewModel
import cl.duoc.aquacheck.viewmodel.DetalleViewModel
import cl.duoc.aquacheck.viewmodel.HistorialViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelsConsultaTest {
    private val dispatcher = StandardTestDispatcher()
    private val registro = PreChequeo(
        id = 7, centro = "Centro Calbuco", buzo = "Alicia", supervisor = "Supervisor simulado",
        fecha = "19-11-2026", estados = emptyList(), observaciones = "", fotos = emptyList(),
        sistolica = 120, diastolica = 80, saturacion = 98, temperatura = 36.5,
        frecuenciaCardiaca = 75, glicemia = 95, alertasEncuesta = emptyList(),
        resultado = Resultado.CUMPLE, faenaId = "fc-101"
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun finalizar() {
        Dispatchers.resetMain()
    }

    @Test
    fun filtraPorCentroBuzoFaenaYEstado() = runTest(dispatcher) {
        val repo = mockk<PreChequeoRepository>()
        val registros = listOf(
            registro,
            registro.copy(id = 8, centro = "Centro Quemchi", buzo = "Martín", faenaId = "fq-202",
                resultado = Resultado.OBSERVADO)
        )
        every { repo.obtenerTodos() } returns flowOf(registros)
        val vm = HistorialViewModel(repo)
        assertEquals(registros, vm.registros.first { it.size == 2 })
        vm.actualizarBusqueda(" MARTÍN ")
        assertEquals(listOf(8), vm.registros.first { it.size == 1 }.map { it.id })
        vm.actualizarFiltro(Resultado.CUMPLE)
        assertTrue(vm.registros.first { it.isEmpty() }.isEmpty())
        vm.actualizarBusqueda("FC-101")
        assertEquals(listOf(registro), vm.registros.first { it.isNotEmpty() })
        vm.actualizarBusqueda("Calbuco")
        assertEquals(listOf(registro), vm.registros.first { it.isNotEmpty() })
    }

    @Test
    fun muestraElEstadoDeSincronizacionDelDetalleElegido() = runTest(dispatcher) {
        val repo = mockk<PreChequeoRepository>()
        val estado = Sincronizacion(7, "remoto")
        every { repo.porId(7) } returns flowOf(registro)
        every { repo.sincronizacion(7) } returns flowOf(estado)
        val vm = DetalleViewModel(SavedStateHandle(mapOf("id" to 7)), repo)
        assertEquals(registro, vm.registro.first { it != null })
        assertEquals(estado, vm.sincronizacion.first { it != null })
    }

    @Test
    fun mantieneCatalogoEnTerrenoYSeRecuperaAlReconectar() = runTest(dispatcher) {
        val repo = mockk<CatalogoRepository>()
        val remoto = CatalogoSimulado.copy(buzos = CatalogoSimulado.buzos.take(1))
        every { repo.catalogo } returns flowOf(remoto)
        coEvery { repo.actualizar(Rol.SUPERVISOR) } throws IOException()
        val vm = CatalogoViewModel(repo)
        assertEquals(remoto, vm.catalogo.first { it.buzos.size == 1 })
        vm.actualizar(Rol.SUPERVISOR)
        assertTrue(vm.desactualizado.value)
        assertEquals(remoto, vm.catalogo.value)
        coEvery { repo.actualizar(Rol.SUPERVISOR) } returns Unit
        vm.actualizar(Rol.SUPERVISOR)
        assertFalse(vm.desactualizado.value)
    }
}
