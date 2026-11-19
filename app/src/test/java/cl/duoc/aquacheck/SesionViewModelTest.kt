package cl.duoc.aquacheck

import cl.duoc.aquacheck.data.PreferenciasSesion
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.model.Usuario
import cl.duoc.aquacheck.viewmodel.SesionViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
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
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SesionViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val preferencias = mockk<PreferenciasSesion>()

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
        every { preferencias.usuario } returns flowOf(null)
        coEvery { preferencias.guardar(any()) } returns Unit
    }

    @After
    fun finalizar() {
        Dispatchers.resetMain()
    }

    @Test
    fun restauraPerfilSinConservarElPin() = runTest(dispatcher) {
        val usuario = Usuario("Supervisor simulado", Rol.SUPERVISOR)
        every { preferencias.usuario } returns flowOf(usuario)
        val vm = SesionViewModel(preferencias) {}
        assertTrue(vm.restaurando.value)
        advanceUntilIdle()
        assertFalse(vm.restaurando.value)
        assertEquals(usuario, vm.usuario.value)
        assertTrue(vm.clave.value.isEmpty())
    }

    @Test
    fun admiteTresRolesYPersisteAltaYSalida() = runTest(dispatcher) {
        var inicios = 0
        val vm = SesionViewModel(preferencias) { inicios++ }
        advanceUntilIdle()
        vm.cambiarRut("no existe")
        vm.cambiarClave("1234")
        assertFalse(vm.entrar())
        assertNull(vm.usuario.value)
        assertTrue(vm.error.value.orEmpty().isNotBlank())
        for (rol in Rol.entries) {
            vm.cambiarRut(" ${rol.name} ")
            vm.cambiarClave(" 1234 ")
            assertTrue(vm.entrar())
            assertEquals(rol, vm.usuario.value?.rol)
            assertNull(vm.error.value)
            assertEquals("", vm.clave.value)
            advanceUntilIdle()
        }
        vm.salir()
        advanceUntilIdle()
        assertNull(vm.usuario.value)
        assertEquals("", vm.rut.value)
        assertEquals(3, inicios)
        coVerify(exactly = 1) { preferencias.guardar(null) }
    }

    @Test
    fun avisaCuandoLaPreferenciaLocalNoPuedeGuardarse() = runTest(dispatcher) {
        coEvery { preferencias.guardar(any()) } throws IOException("Disco de prueba")
        val vm = SesionViewModel(preferencias) { error("No debe programar una sesión sin persistir") }
        advanceUntilIdle()
        vm.cambiarRut("buzo")
        vm.cambiarClave("incorrecta")
        assertFalse(vm.entrar())
        vm.cambiarClave("1234")
        assertTrue(vm.entrar())
        advanceUntilIdle()
        assertTrue(vm.error.value.orEmpty().contains("No se pudo guardar"))
    }
}
