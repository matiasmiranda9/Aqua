package cl.duoc.aquacheck

import cl.duoc.aquacheck.domain.Descanso
import cl.duoc.aquacheck.domain.DatosValidacion
import cl.duoc.aquacheck.domain.Elegibilidad
import cl.duoc.aquacheck.domain.PuertoCapitania
import cl.duoc.aquacheck.domain.RangoProfundidad
import cl.duoc.aquacheck.domain.Reglas
import cl.duoc.aquacheck.domain.SignosSimulados
import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.CatalogoSimulado
import cl.duoc.aquacheck.model.EquipoEvidencia
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.FichaBuzo
import cl.duoc.aquacheck.model.Resultado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de las reglas críticas de la EFT: descanso, puerto, habilitación, evidencia sobre 20 m y emergencia. */
class ReglasEftTest {
    private val base = DatosValidacion(
        faenaIdentificada = true,
        buzoIdentificado = true,
        edad = 34,
        imc = 23.0,
        examenVigente = true,
        puntajeCalbuco = 85,
        testEsfuerzoVigente = true,
        encuestaRespondida = true,
        alertasEncuesta = emptySet(),
        signos = SignosSimulados(120, 80, 98, 36.5, 75, 95),
        estados = List(CHECKLIST.size) { Estado.CUMPLE },
        equiposConFoto = EquipoEvidencia.entries.toSet(),
        observaciones = "",
        buzoId = "bz-01",
        rangoProfundidad = RangoProfundidad.R11_20,
        emergenciaId = "bz-02",
        emergenciaListo = true,
        puertoCerrado = false,
        descansoRestanteMinutos = 0,
        bloqueosAsignacion = emptyList()
    )

    private val hora = 3_600_000L

    @Test
    fun faenaCompletaQuedaAprobadaParaRevision() {
        val evaluacion = Reglas.evaluar(base)
        assertEquals(Resultado.CUMPLE, evaluacion.resultado)
        assertTrue(evaluacion.permiteCierre)
        assertTrue("Aprobada para revisión" in Resultado.CUMPLE.texto)
        assertTrue("Bloqueada" in Resultado.REQUIERE_REVISION.texto)
        assertTrue("Observada" in Resultado.OBSERVADO.texto)
    }

    @Test
    fun descansoDe24HorasBloqueaYSeResuelveAlPasarElTiempo() {
        val ahora = 100 * hora
        assertEquals(24 * 60L, Descanso.restanteMinutos(ahora, ahora))
        assertEquals(12 * 60L, Descanso.restanteMinutos(ahora - 12 * hora, ahora))
        assertEquals(1L, Descanso.restanteMinutos(ahora - 24 * hora + 30_000, ahora))
        assertEquals(0L, Descanso.restanteMinutos(ahora - 24 * hora, ahora))
        assertEquals(0L, Descanso.restanteMinutos(ahora - 30 * hora, ahora))
        assertEquals(0L, Descanso.restanteMinutos(null, ahora))
        assertEquals(0L, Descanso.restanteMinutos(0L, ahora))
        assertEquals(24 * 60L, Descanso.restanteMinutos(ahora + hora, ahora))
        assertEquals("5 h 30 min", Descanso.texto(330))

        val bloqueada = Reglas.evaluar(base.copy(descansoRestanteMinutos = 330))
        assertEquals(Resultado.REQUIERE_REVISION, bloqueada.resultado)
        assertFalse(bloqueada.permiteCierre)
        assertTrue(bloqueada.bloqueos.any { "descanso" in it && "5 h 30 min" in it })

        assertEquals(Resultado.CUMPLE, Reglas.evaluar(base.copy(descansoRestanteMinutos = 0)).resultado)
    }

    @Test
    fun puertoCerradoBloqueaLaFaenaYExplicaElMotivo() {
        val cerrado = Reglas.evaluar(base.copy(puertoCerrado = true))
        assertEquals(Resultado.REQUIERE_REVISION, cerrado.resultado)
        assertTrue(cerrado.bloqueos.any { "Capitanía de Puerto" in it && "mal clima" in it })
        assertEquals(Resultado.CUMPLE, Reglas.evaluar(base.copy(puertoCerrado = false)).resultado)
    }

    @Test
    fun climaProponeElEstadoDelPuertoSegunRafagasYTormenta() {
        assertTrue(PuertoCapitania.sugerir(50.0, 3).cerrado)
        assertTrue(PuertoCapitania.sugerir(20.0, 95).cerrado)
        assertTrue(PuertoCapitania.sugerir(20.0, 99).detalle.contains("tormenta"))
        val apto = PuertoCapitania.sugerir(49.9, 2)
        assertFalse(apto.cerrado)
        assertTrue(apto.detalle.contains("aptas"))
        assertTrue(PuertoCapitania.sugerir(61.7, 0).detalle.contains("61 km/h"))
    }

    @Test
    fun sobre20MetrosExigeFotoDeLaMaletaDeSeguridad() {
        for (rango in listOf(RangoProfundidad.R21_30, RangoProfundidad.R31_40)) {
            assertTrue(rango.exigeEvidenciaSeguridad)
            val sinFoto = Reglas.evaluar(
                base.copy(rangoProfundidad = rango, equiposConFoto = base.equiposConFoto - EquipoEvidencia.AIRE)
            )
            assertEquals(Resultado.REQUIERE_REVISION, sinFoto.resultado)
            assertFalse(sinFoto.permiteCierre)
            assertTrue(sinFoto.bloqueos.any { "sobre 20 m" in it && EquipoEvidencia.AIRE.texto in it })
            assertEquals(1, sinFoto.bloqueos.count { EquipoEvidencia.AIRE.texto in it })
            assertEquals(Resultado.CUMPLE, Reglas.evaluar(base.copy(rangoProfundidad = rango)).resultado)
        }
        for (rango in listOf(RangoProfundidad.R1_10, RangoProfundidad.R11_20)) {
            assertFalse(rango.exigeEvidenciaSeguridad)
        }
        val generica = Reglas.evaluar(base.copy(equiposConFoto = base.equiposConFoto - EquipoEvidencia.AIRE))
        assertTrue(generica.bloqueos.any { "Falta evidencia obligatoria" in it })
    }

    @Test
    fun exigeRangoDeProfundidadYBuzoDeEmergenciaDistinto() {
        assertTrue(Reglas.evaluar(base.copy(rangoProfundidad = null)).bloqueos.any { "rango de profundidad" in it })
        assertTrue(Reglas.evaluar(base.copy(emergenciaId = "")).bloqueos.any { "Asigna un buzo de emergencia" in it })
        assertTrue(Reglas.evaluar(base.copy(emergenciaId = "bz-01")).bloqueos.any { "distinto" in it })
        val noListo = Reglas.evaluar(base.copy(emergenciaListo = false))
        assertEquals(Resultado.REQUIERE_REVISION, noListo.resultado)
        assertTrue(noListo.bloqueos.any { "equipamiento" in it })
    }

    @Test
    fun habilitacionDelBuzoSeCalculaDesdeLaFicha() {
        val alicia = CatalogoSimulado.buzos.first { it.id == "bz-01" }
        val daniela = CatalogoSimulado.buzos.first { it.id == "bz-03" }
        assertTrue(Elegibilidad.motivos(alicia, "calbuco", "Centro Calbuco").isEmpty())
        assertTrue(Elegibilidad.motivos(daniela, "quemchi", "Centro Quemchi").any { "no está habilitado" in it })
        assertTrue(Elegibilidad.motivos(alicia, "quinchao", "Centro Quinchao").any { "no está asociado" in it })
        val sinGrado = FichaBuzo("bz-99", "Sin grado", 30, puntajeEscuela = null, habilitado = true, centrosIds = listOf("calbuco"))
        assertEquals(1, Elegibilidad.motivos(sinGrado, "calbuco", "Centro Calbuco").size)
        assertTrue(Elegibilidad.motivos(sinGrado, "calbuco", "Centro Calbuco").single().contains("puntaje o grado"))

        val motivos = Elegibilidad.motivos(daniela, "quemchi", "Centro Quemchi")
        val bloqueada = Reglas.evaluar(base.copy(bloqueosAsignacion = motivos))
        assertEquals(Resultado.REQUIERE_REVISION, bloqueada.resultado)
        assertTrue(bloqueada.bloqueos.containsAll(motivos))
    }

    @Test
    fun rangosSeResuelvenPorNombre() {
        assertEquals(RangoProfundidad.R21_30, RangoProfundidad.desdeNombre("R21_30"))
        assertNull(RangoProfundidad.desdeNombre(""))
        assertNull(RangoProfundidad.desdeNombre(null))
        assertEquals(listOf(10, 20, 30, 40), RangoProfundidad.entries.map { it.maxMetros })
    }
}
