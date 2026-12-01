package cl.duoc.aquacheck

import cl.duoc.aquacheck.domain.CriteriosSimulados
import cl.duoc.aquacheck.domain.DatosValidacion
import cl.duoc.aquacheck.domain.RangoProfundidad
import cl.duoc.aquacheck.domain.Reglas
import cl.duoc.aquacheck.domain.SignosSimulados
import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.EquipoEvidencia
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.PREGUNTAS_SALUD
import cl.duoc.aquacheck.model.Resultado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReglasTest {
    private val completos = DatosValidacion(
        faenaIdentificada = true,
        buzoIdentificado = true,
        edad = 45,
        imc = 23.0,
        examenVigente = true,
        puntajeCalbuco = 83,
        testEsfuerzoVigente = false,
        encuestaRespondida = true,
        alertasEncuesta = emptySet(),
        signos = SignosSimulados(120, 80, 98, 36.5, 75, 95),
        estados = List(CHECKLIST.size) { Estado.CUMPLE },
        equiposConFoto = EquipoEvidencia.entries.toSet(),
        observaciones = "",
        buzoId = "bz-01",
        rangoProfundidad = RangoProfundidad.R1_10,
        emergenciaId = "bz-02",
        emergenciaListo = true,
        puertoCerrado = false,
        descansoRestanteMinutos = 0,
        bloqueosAsignacion = emptyList()
    )

    @Test
    fun otorgaVerdeConDatosCompletosIncluidosLosLimitesDeEdad() {
        for (datos in listOf(completos, completos.copy(edad = 48, testEsfuerzoVigente = true))) {
            val evaluacion = Reglas.evaluar(datos)
            assertEquals(Resultado.CUMPLE, evaluacion.resultado)
            assertTrue(evaluacion.permiteCierre)
            assertTrue(evaluacion.motivos.isEmpty())
        }
    }

    @Test
    fun exigeTestVigenteAlSuperarEdadConfigurada() {
        for (testVigente in listOf(false, null)) {
            val datos = completos.copy(edad = 46, testEsfuerzoVigente = testVigente)
            val evaluacion = Reglas.evaluar(datos)
            assertEquals(Resultado.REQUIERE_REVISION, evaluacion.resultado)
            assertTrue(evaluacion.bloqueos.any { "Mayor de 45" in it })
            assertFalse(evaluacion.permiteCierre)
        }
        val menor = Reglas.evaluar(completos, CriteriosSimulados(edadMaximaSinTest = 44))
        assertTrue(menor.bloqueos.any { "Mayor de 44" in it })
    }

    @Test
    fun bloqueaEquipoCriticoAusentePendienteONoCumpleYExigeCadaFoto() {
        val indice = CHECKLIST.indexOfFirst { it.evidencia == EquipoEvidencia.FILTROS }
        for (estados in listOf(emptyList(), completos.estados.conEstado(indice, Estado.NO_CUMPLE))) {
            val evaluacion = Reglas.evaluar(completos.copy(estados = estados))
            assertEquals(Resultado.REQUIERE_REVISION, evaluacion.resultado)
            assertTrue(evaluacion.bloqueos.any { "Compresor" in it })
        }
        for (equipo in EquipoEvidencia.entries) {
            val evaluacion = Reglas.evaluar(completos.copy(equiposConFoto = completos.equiposConFoto - equipo))
            assertEquals(Resultado.REQUIERE_REVISION, evaluacion.resultado)
            assertTrue(evaluacion.bloqueos.any { equipo.texto in it })
        }
    }

    @Test
    fun muestraAmarilloAnteObservacionesNoCriticas() {
        val indice = CHECKLIST.indexOfFirst { !it.critico }
        for (estado in listOf(Estado.OBSERVADO, Estado.NO_CUMPLE, Estado.PENDIENTE)) {
            val evaluacion = Reglas.evaluar(completos.copy(estados = completos.estados.conEstado(indice, estado)))
            assertEquals(Resultado.OBSERVADO, evaluacion.resultado)
            assertFalse(evaluacion.permiteCierre)
            assertTrue(evaluacion.observaciones.any { CHECKLIST[indice].nombre in it })
        }
        val descanso = completos.copy(alertasEncuesta = setOf(PREGUNTAS_SALUD.first()))
        assertEquals(Resultado.OBSERVADO, Reglas.evaluar(descanso).resultado)
    }

    @Test
    fun rechazaAntecedentesYSignosNoValidos() {
        val faltantes = completos.copy(
            faenaIdentificada = false,
            buzoIdentificado = false,
            edad = null,
            imc = null,
            examenVigente = false,
            puntajeCalbuco = 69,
            encuestaRespondida = false,
            alertasEncuesta = PREGUNTAS_SALUD.drop(1).toSet(),
            signos = SignosSimulados()
        )
        assertEquals(10, Reglas.evaluar(faltantes).bloqueos.size)
        val imcInvalidos = listOf(Double.NaN, Double.POSITIVE_INFINITY, 18.4, 30.0)
        imcInvalidos.forEach { imc ->
            assertTrue(Reglas.evaluar(completos.copy(imc = imc)).bloqueos.any { "IMC" in it })
        }
        val signos = completos.signos
        val signosInvalidos = listOf(
            signos.copy(sistolica = 80),
            signos.copy(diastolica = 90),
            signos.copy(saturacion = 92),
            signos.copy(temperatura = Double.NaN),
            signos.copy(temperatura = 39.0),
            signos.copy(frecuenciaCardiaca = 120),
            signos.copy(glicemia = 300)
        )
        signosInvalidos.forEach {
            assertEquals(Resultado.REQUIERE_REVISION, Reglas.evaluar(completos.copy(signos = it)).resultado)
        }
    }

    private fun List<Estado>.conEstado(indice: Int, estado: Estado): List<Estado> =
        mapIndexed { i, valor -> if (i == indice) estado else valor }
}
