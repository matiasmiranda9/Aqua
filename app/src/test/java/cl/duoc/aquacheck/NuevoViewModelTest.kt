package cl.duoc.aquacheck

import androidx.lifecycle.SavedStateHandle
import cl.duoc.aquacheck.data.PreChequeoRepository
import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.EquipoEvidencia
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.model.Usuario
import cl.duoc.aquacheck.viewmodel.NuevoViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
class NuevoViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repo = mockk<PreChequeoRepository>()
    private val supervisor = Usuario("Supervisor simulado", Rol.SUPERVISOR)
    private val buzo = Usuario("Buzo simulado", Rol.BUZO)

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
        every { repo.lineasBase(any(), any()) } returns flowOf(emptyList())
    }

    @After
    fun finalizar() {
        Dispatchers.resetMain()
    }

    @Test
    fun guardaIncumplimientoConMotivosPeroBloqueaSolicitudYRetoquesInvalidos() = runTest(dispatcher) {
        val capturado = mutableListOf<PreChequeo>()
        coEvery { repo.guardar(capture(capturado)) } returns 9
        val vm = NuevoViewModel(repo, SavedStateHandle()) { 1234 }
        vm.guardar(supervisor)
        assertTrue(vm.ui.value.error.orEmpty().contains("catálogo"))
        vm.seleccionarFaena("fc-101", "Centro Calbuco", "bz-02", "Martín Soto", 48)
        vm.cambiarEstado(99, Estado.CUMPLE)
        vm.guardar(Usuario("Jefe", Rol.JEFE))
        assertTrue(vm.ui.value.error.orEmpty().contains("solo puede consultar"))
        vm.guardar(buzo, cerrar = true)
        assertTrue(vm.ui.value.error.orEmpty().contains("supervisor"))
        vm.guardar(supervisor, cerrar = true)
        assertTrue(vm.ui.value.error.orEmpty().contains("alertas"))
        vm.guardar(buzo)
        vm.guardar(buzo)
        advanceUntilIdle()
        assertEquals(1, capturado.size)
        assertEquals(9, vm.ui.value.idGuardado)
        assertFalse(capturado.single().cerrado)
        assertEquals(Resultado.REQUIERE_REVISION, capturado.single().resultado)
        assertTrue(capturado.single().motivos.any { "Mayor de 45" in it })
        coVerify(exactly = 1) { repo.guardar(any()) }
    }

    @Test
    fun conservaEvidenciaYFormularioEnSavedStateYPermiteReintentarGuardado() = runTest(dispatcher) {
        val estado = SavedStateHandle()
        val hora = 10000L
        val vm = NuevoViewModel(repo, estado) { hora }
        assertTrue(vm.lineasBase.first().isEmpty())
        vm.seleccionarFaena("fc-101", "Centro Calbuco", "bz-01", "Alicia Rojas", 34)
        vm.actualizar {
            copy(imc = "23,5", examenVigente = true, puntajeCalbuco = "84", testEsfuerzoVigente = false,
                encuestaRespondida = true, sistolica = "120", diastolica = "80", saturacion = "98",
                temperatura = "36,5", frecuenciaCardiaca = "75", glicemia = "95")
        }
        CHECKLIST.indices.forEach { vm.cambiarEstado(it, Estado.CUMPLE) }
        EquipoEvidencia.entries.forEach { vm.guardarFoto(it, "file:///simulada/${it.name}.jpg") }
        vm.guardarComparacion(EquipoEvidencia.FILTROS, " revisión previa ")
        val restaurado = NuevoViewModel(repo, estado) { hora }
        assertEquals(Resultado.CUMPLE, restaurado.ui.value.evaluacion.resultado)
        assertEquals(4, restaurado.ui.value.fotosEquipos.size)
        coEvery { repo.guardar(any()) } throws IOException()
        restaurado.guardar(supervisor, cerrar = true)
        advanceUntilIdle()
        assertFalse(restaurado.ui.value.guardando)
        assertTrue(restaurado.ui.value.error.orEmpty().contains("Reintenta"))
        val capturado = mutableListOf<PreChequeo>()
        coEvery { repo.guardar(capture(capturado)) } returns 11
        restaurado.guardar(supervisor, cerrar = true)
        advanceUntilIdle()
        assertEquals(11, restaurado.ui.value.idGuardado)
        val registro = capturado.single()
        assertTrue(registro.cerrado)
        assertEquals(4, registro.evidencias.size)
        assertEquals(hora, registro.fechaEpochMillis)
        assertEquals("revisión previa", registro.evidencias.single { it.equipo == EquipoEvidencia.FILTROS }.observacion)
    }
}
