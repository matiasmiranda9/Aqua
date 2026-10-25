package cl.duoc.aquacheck

import cl.duoc.aquacheck.domain.Reglas
import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.NivelSalud
import cl.duoc.aquacheck.model.Resultado
import org.junit.Assert.assertEquals
import org.junit.Test

class ReglasTest {
    private val todoCumple = List(CHECKLIST.size) { Estado.CUMPLE }

    @Test fun todoCumple_esCumple() =
        assertEquals(Resultado.CUMPLE, Reglas.resultado(todoCumple, NivelSalud.NORMAL))

    @Test fun itemNoCriticoObservado_esObservado() {
        val estados = todoCumple.toMutableList().also { it[CHECKLIST.indexOfFirst { i -> !i.critico }] = Estado.OBSERVADO }
        assertEquals(Resultado.OBSERVADO, Reglas.resultado(estados, NivelSalud.NORMAL))
    }

    @Test fun itemCriticoNoCumple_requiereRevision() {
        val estados = todoCumple.toMutableList().also { it[0] = Estado.NO_CUMPLE }
        assertEquals(Resultado.REQUIERE_REVISION, Reglas.resultado(estados, NivelSalud.NORMAL))
    }

    @Test fun saludCritica_requiereRevision() =
        assertEquals(Resultado.REQUIERE_REVISION, Reglas.resultado(todoCumple, NivelSalud.CRITICO))

    @Test fun saturacionBaja_esCritico() =
        assertEquals(NivelSalud.CRITICO, Reglas.nivelSalud(120, 80, 90, 0))

    @Test fun alertaEnEncuesta_esAtencion() =
        assertEquals(NivelSalud.ATENCION, Reglas.nivelSalud(120, 80, 98, 1))
}

