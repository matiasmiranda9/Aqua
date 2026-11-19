package cl.duoc.aquacheck.ui.screens

import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.Resultado
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class DashboardDatosTest {
    private val hoy = LocalDate.of(2026, 11, 19)

    @Test
    fun agrupaSemaforosYFaenasConFechasNuevasYPrevias() {
        val registros = listOf(
            registro(Resultado.CUMPLE, "F-01", "inconsistente", Instant.parse("2026-11-20T01:30:00Z").toEpochMilli()),
            registro(Resultado.OBSERVADO, "F-01", "19-11-2026 08:15"),
            registro(Resultado.REQUIERE_REVISION, "F-02", "13-11-2026 08:15"),
            registro(Resultado.CUMPLE, "", "12-11-2026 08:15"),
            registro(Resultado.OBSERVADO, "", "fecha inválida")
        )

        val resumen = resumenDashboard(registros, hoy)

        assertEquals(5, resumen.total)
        assertEquals(2, resumen.faenas)
        assertEquals(2, resumen.verdes)
        assertEquals(2, resumen.amarillos)
        assertEquals(1, resumen.rojos)
        assertEquals(listOf(1, 0, 0, 0, 0, 0, 2), resumen.semana.map { it.cantidad })
    }

    @Test
    fun devuelveSieteDiasSinInventarRegistros() {
        val resumen = resumenDashboard(emptyList(), hoy)

        assertEquals(0, resumen.total)
        assertEquals(0, resumen.faenas)
        assertEquals(0, resumen.verdes)
        assertEquals(0, resumen.amarillos)
        assertEquals(0, resumen.rojos)
        assertEquals(hoy.minusDays(6), resumen.semana.first().fecha)
        assertEquals(hoy, resumen.semana.last().fecha)
        assertEquals(List(7) { 0 }, resumen.semana.map { it.cantidad })
    }

    private fun registro(resultado: Resultado, faena: String, fecha: String, fechaEpoch: Long = 0) =
        PreChequeo(
            centro = "Centro de prueba",
            buzo = "Buzo ficticio",
            supervisor = "Supervisor de prueba",
            fecha = fecha,
            estados = emptyList(),
            observaciones = "",
            fotos = emptyList(),
            sistolica = 120,
            diastolica = 80,
            saturacion = 98,
            temperatura = 36.6,
            frecuenciaCardiaca = 70,
            glicemia = 94,
            alertasEncuesta = emptyList(),
            resultado = resultado,
            faenaId = faena,
            fechaEpochMillis = fechaEpoch
        )
}
