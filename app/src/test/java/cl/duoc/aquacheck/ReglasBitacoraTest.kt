package cl.duoc.aquacheck

import cl.duoc.aquacheck.domain.MedicionesInmersion
import cl.duoc.aquacheck.domain.ReglasBitacora
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasBitacoraTest {
    @Test
    fun aceptaDecimalesEnEspanolYLimitesExactos() {
        assertEquals(MedicionesInmersion(18.5, 25, 24.0, 9.0), ReglasBitacora.mediciones("18,5", " 25 ", "24", "9"))
        assertTrue(ReglasBitacora.alertas(24.0, 9.0).isEmpty())
    }

    @Test
    fun rechazaMedicionesIncompletasNoFinitasOImposibles() {
        assertNull(ReglasBitacora.mediciones("0", "10", "20", "7"))
        assertNull(ReglasBitacora.mediciones("NaN", "10", "20", "7"))
        assertNull(ReglasBitacora.mediciones("10", "1.2", "20", "7"))
        assertNull(ReglasBitacora.mediciones("10", "0", "20", "7"))
        assertNull(ReglasBitacora.mediciones("10", "15", "-1", "7"))
        assertNull(ReglasBitacora.mediciones("10", "15", "20", "Infinity"))
    }

    @Test
    fun comunicaAmbosExcesosAlJefe() {
        assertEquals(1, ReglasBitacora.alertas(24.1, 9.0).size)
        assertEquals(1, ReglasBitacora.alertas(24.0, 9.1).size)
        assertEquals(2, ReglasBitacora.alertas(24.1, 9.1).size)
    }
}
