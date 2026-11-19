package cl.duoc.aquacheck.weather

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class ClimaViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repositorio = mockk<ClimaRepository>()
    private val previo = ClimaCalbuco(LocalDateTime.of(2026, 11, 19, 9, 0), 10.0, 12.0, 20.0, 3)

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
        every { repositorio.clima } returns MutableStateFlow(previo)
    }

    @After
    fun restaurar() {
        Dispatchers.resetMain()
    }

    @Test
    fun publicaCargaYResultadoSinDuplicarSolicitudes() = runTest(dispatcher) {
        val respuesta = CompletableDeferred<Unit>()
        coEvery { repositorio.actualizar() } coAnswers { respuesta.await() }
        val viewModel = ClimaViewModel(repositorio)
        backgroundScope.launch { viewModel.estado.collect {} }
        runCurrent()

        assertEquals(ClimaUi(previo, ConsultaClima.INACTIVA), viewModel.estado.value)
        viewModel.actualizar()
        viewModel.actualizar()
        runCurrent()
        assertEquals(ClimaUi(previo, ConsultaClima.ACTUALIZANDO), viewModel.estado.value)

        respuesta.complete(Unit)
        runCurrent()
        assertEquals(ClimaUi(previo, ConsultaClima.DISPONIBLE), viewModel.estado.value)
        coVerify(exactly = 1) { repositorio.actualizar() }
    }

    @Test
    fun mantieneLecturaGuardadaAnteFallaDeRed() = runTest(dispatcher) {
        coEvery { repositorio.actualizar() } throws IOException("Sin conexión")
        val viewModel = ClimaViewModel(repositorio)
        backgroundScope.launch { viewModel.estado.collect {} }
        viewModel.actualizar()
        runCurrent()
        assertEquals(ClimaUi(previo, ConsultaClima.ERROR), viewModel.estado.value)
    }
}
