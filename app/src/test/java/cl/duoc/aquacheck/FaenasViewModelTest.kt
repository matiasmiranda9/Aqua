package cl.duoc.aquacheck

import cl.duoc.aquacheck.data.FaseFaena
import cl.duoc.aquacheck.data.PreChequeoRepository
import cl.duoc.aquacheck.data.Sincronizacion
import cl.duoc.aquacheck.domain.MedicionesInmersion
import cl.duoc.aquacheck.model.Bitacora
import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.model.Usuario
import cl.duoc.aquacheck.model.visiblePara
import cl.duoc.aquacheck.viewmodel.FaenasViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FaenasViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repo = mockk<PreChequeoRepository>()
    private val registros = MutableStateFlow(emptyList<PreChequeo>())
    private val bitacoras = MutableStateFlow(emptyList<Bitacora>())
    private val estados = MutableStateFlow(emptyList<Sincronizacion>())
    private val supervisor = Usuario("Supervisor simulado", Rol.SUPERVISOR)
    private val jefe = Usuario("Jefe simulado", Rol.JEFE)
    private val buzo = Usuario("Buzo simulado", Rol.BUZO)
    private val registro = PreChequeo(
        id = 7, centro = "Centro Calbuco", buzo = "Alicia", supervisor = "Supervisor",
        fecha = "2026-11-19", estados = emptyList(), observaciones = "", fotos = emptyList(),
        sistolica = 120, diastolica = 80, saturacion = 98, temperatura = 36.5, frecuenciaCardiaca = 75,
        glicemia = 95, alertasEncuesta = emptyList(), resultado = Resultado.REQUIERE_REVISION,
        faenaId = "fc-101", fechaEpochMillis = 1000, motivos = listOf("Falta evidencia")
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
        every { repo.obtenerTodos() } returns registros
        every { repo.obtenerBitacoras() } returns bitacoras
        every { repo.sincronizaciones() } returns estados
        every { repo.conectividad } returns MutableStateFlow(true)
    }

    @After
    fun cerrar() {
        Dispatchers.resetMain()
    }

    @Test
    fun controlaPermisosYEsperasDeAprobacionEInicio() = runTest(dispatcher) {
        coEvery { repo.aprobarPreChequeo(7, supervisor.nombre) } returns true
        coEvery { repo.iniciarFaena(7, supervisor.nombre) } returns false
        val vm = FaenasViewModel(repo)

        vm.aprobar(7, buzo)
        vm.iniciar(7, jefe)
        assertNull(vm.mensaje.value)
        vm.aprobar(7, supervisor)
        assertTrue(vm.procesando.value)
        vm.iniciar(7, supervisor)
        advanceUntilIdle()
        assertTrue(vm.mensaje.value.orEmpty().contains("pendiente"))
        assertFalse(vm.procesando.value)
        coVerify(exactly = 0) { repo.iniciarFaena(any(), any()) }

        vm.iniciar(7, supervisor)
        advanceUntilIdle()
        assertTrue(vm.mensaje.value.orEmpty().contains("requiere una aprobación"))
        vm.limpiarMensaje()
        assertNull(vm.mensaje.value)
    }

    @Test
    fun escribeBitacoraYReintentoSinOcultarErrores() = runTest(dispatcher) {
        coEvery { repo.guardarBitacora(any()) } returns Unit
        coEvery { repo.revisarBitacora(7, jefe.nombre) } throws IllegalStateException()
        coEvery { repo.reintentarSincronizacion() } returns Unit
        val vm = FaenasViewModel(repo)
        val mediciones = MedicionesInmersion(14.0, 20, 25.0, 9.0)

        vm.guardarBitacora(registro, buzo, mediciones, "CENSUS", "")
        vm.guardarBitacora(registro, supervisor, mediciones, "CENSUS", " simulada ")
        advanceUntilIdle()
        coVerify(exactly = 1) {
            repo.guardarBitacora(match {
                it.preChequeoId == "7" && it.descenso == 25.0 && it.observaciones == "simulada" &&
                    it.origen == "CENSUS" && it.responsable == supervisor.nombre
            })
        }
        vm.revisarAlertas(7, supervisor)
        vm.revisarAlertas(7, jefe)
        advanceUntilIdle()
        coVerify(exactly = 1) { repo.revisarBitacora(any(), any()) }
        assertTrue(vm.mensaje.value.orEmpty().contains("No se pudo"))

        vm.reintentar()
        advanceUntilIdle()
        assertTrue(vm.mensaje.value.orEmpty().contains("reintento"))
    }

    @Test
    fun combinaAlertasHistoricasYSincronizadasSinDuplicarMotivos() = runTest(dispatcher) {
        registros.value = listOf(registro)
        bitacoras.value = listOf(
            Bitacora("7", "fc-101", "Alicia", 2000, 12.0, 10, 25.0, 10.0, "CENSUS",
                "", "Supervisor", "Jefe", 3000)
        )
        estados.value = listOf(Sincronizacion(
            7, "remoto", fase = FaseFaena.BLOQUEADA, motivosServidor = listOf("Falta evidencia", "Examen pendiente")
        ))
        val vm = FaenasViewModel(repo)
        val alertas = vm.alertas.first { it.size == 4 }

        assertEquals(2, alertas.count { it.postInmersion && it.revisadaPor == "Jefe" })
        assertEquals(1, alertas.count { it.descripcion.endsWith("Falta evidencia") })
        assertFalse(registro.visiblePara(Rol.BUZO))
        assertTrue(registro.copy(rolResponsable = Rol.BUZO).visiblePara(Rol.BUZO))
        assertTrue(registro.visiblePara(Rol.JEFE))
    }
}
