package cl.duoc.aquacheck.weather

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.LocalDateTime

class ClimaRepositoryTest {
    private val servicio = mockk<ClimaApi>()
    private val cache = PreferenciasEnMemoria()
    private val repositorio = ClimaRepository(servicio, cache)
    private val condiciones = CondicionesClima("2026-11-19T08:15", 9.4, 11.0, 19.5, 61)

    @Test
    fun guardaCondicionesYConservaCacheAnteRespuestaInvalida() = runTest {
        assertNull(repositorio.clima.first())
        coEvery { servicio.condiciones() } returns RespuestaClima(condiciones)
        repositorio.actualizar()

        val guardado = repositorio.clima.first()
        assertEquals(ClimaCalbuco(LocalDateTime.of(2026, 11, 19, 8, 15), 9.4, 11.0, 19.5, 61), guardado)
        assertEquals("Lluvia", guardado?.condicion)

        coEvery { servicio.condiciones() } returns RespuestaClima()
        assertTrue(runCatching { repositorio.actualizar() }.exceptionOrNull() is IOException)
        assertEquals(guardado, repositorio.clima.first())
    }

    @Test
    fun rechazaObservacionesIncompletasOIncoherentes() {
        val invalidas = listOf(
            condiciones.copy(time = null),
            condiciones.copy(time = "ayer"),
            condiciones.copy(temperatura = Double.NaN),
            condiciones.copy(viento = -1.0),
            condiciones.copy(rafagas = Double.POSITIVE_INFINITY),
            condiciones.copy(codigo = null),
            condiciones.copy(codigo = 100)
        )
        invalidas.forEach { dato ->
            assertTrue(runCatching { dato.aClima() }.exceptionOrNull() is IOException)
        }
    }

    @Test
    fun interpretaCodigosMeteorologicos() {
        val interpretaciones = mapOf(
            0 to "Despejado",
            1 to "Parcialmente nublado",
            2 to "Parcialmente nublado",
            3 to "Cubierto",
            45 to "Niebla",
            48 to "Niebla",
            51 to "Llovizna",
            53 to "Llovizna",
            55 to "Llovizna",
            56 to "Llovizna",
            57 to "Llovizna",
            61 to "Lluvia",
            63 to "Lluvia",
            65 to "Lluvia",
            66 to "Lluvia",
            67 to "Lluvia",
            80 to "Lluvia",
            81 to "Lluvia",
            82 to "Lluvia",
            71 to "Nieve",
            73 to "Nieve",
            75 to "Nieve",
            77 to "Nieve",
            85 to "Nieve",
            86 to "Nieve",
            95 to "Tormenta",
            96 to "Tormenta",
            99 to "Tormenta",
            4 to "Condición sin clasificar"
        )
        interpretaciones.forEach { (codigo, condicion) ->
            assertEquals(condicion, condiciones.copy(codigo = codigo).aClima().condicion)
        }
    }

    @Test
    fun errorDeLecturaSeInterpretaComoCacheVacia() = runTest {
        val preferencias = mockk<DataStore<Preferences>>()
        io.mockk.every { preferencias.data } returns flow { throw IOException("Cache inaccesible") }
        assertNull(ClimaRepository(servicio, preferencias).clima.first())
    }

    private class PreferenciasEnMemoria : DataStore<Preferences> {
        private val contenido = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = contenido
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            transform(contenido.value).also { contenido.value = it }
    }
}
