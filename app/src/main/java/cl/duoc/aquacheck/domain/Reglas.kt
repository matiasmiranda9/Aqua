package cl.duoc.aquacheck.domain

import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.EquipoEvidencia
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.PREGUNTAS_SALUD
import cl.duoc.aquacheck.model.Resultado

data class CriteriosSimulados(
    val edadAdmitida: IntRange = 18..75,
    val edadMaximaSinTest: Int = 45,
    val imcMinimo: Double = 18.5,
    val imcMaximoExclusivo: Double = 30.0,
    val puntajeAdmitido: IntRange = 70..100,
    val sistolica: IntRange = 90..139,
    val diastolica: IntRange = 60..89,
    val saturacion: IntRange = 95..100,
    val temperatura: ClosedFloatingPointRange<Double> = 35.0..37.5,
    val frecuenciaCardiaca: IntRange = 50..100,
    val glicemia: IntRange = 70..140
)

data class SignosSimulados(
    val sistolica: Int? = null,
    val diastolica: Int? = null,
    val saturacion: Int? = null,
    val temperatura: Double? = null,
    val frecuenciaCardiaca: Int? = null,
    val glicemia: Int? = null
)

data class DatosValidacion(
    val faenaIdentificada: Boolean,
    val buzoIdentificado: Boolean,
    val edad: Int?,
    val imc: Double?,
    val examenVigente: Boolean?,
    val puntajeCalbuco: Int?,
    val testEsfuerzoVigente: Boolean?,
    val encuestaRespondida: Boolean,
    val alertasEncuesta: Set<String>,
    val signos: SignosSimulados,
    val estados: List<Estado>,
    val equiposConFoto: Set<EquipoEvidencia>,
    val observaciones: String
)

data class Evaluacion(
    val resultado: Resultado,
    val bloqueos: List<String>,
    val observaciones: List<String>
) {
    val permiteCierre = resultado == Resultado.CUMPLE
    val motivos = bloqueos + observaciones
}

object Reglas {
    fun evaluar(
        datos: DatosValidacion,
        criterios: CriteriosSimulados = CriteriosSimulados()
    ): Evaluacion {
        val bloqueos = buildList {
            if (!datos.faenaIdentificada) add("Selecciona un centro y una faena del catálogo.")
            if (!datos.buzoIdentificado) add("Selecciona la ficha de un buzo simulado.")
            if (datos.edad !in criterios.edadAdmitida) add("Edad ausente o fuera del rango académico de la ficha.")
            if (datos.imc == null || !datos.imc.isFinite() ||
                datos.imc < criterios.imcMinimo || datos.imc >= criterios.imcMaximoExclusivo
            ) add("IMC ausente o fuera del rango académico.")
            if (datos.examenVigente != true) add("El examen preocupacional simulado debe estar vigente.")
            if (datos.puntajeCalbuco !in criterios.puntajeAdmitido) {
                add("Puntaje de la Escuela de Buceo de Calbuco ausente o fuera del rango académico.")
            }
            if ((datos.edad ?: 0) > criterios.edadMaximaSinTest && datos.testEsfuerzoVigente != true) {
                add("Mayor de ${criterios.edadMaximaSinTest} años sin test de esfuerzo vigente.")
            }
            if (!datos.encuestaRespondida) add("Falta confirmar la encuesta preventiva completa.")
            datos.alertasEncuesta.filter { it in PREGUNTAS_SALUD.drop(1) }.forEach {
                add("La encuesta preventiva reporta: ${it.trim('¿', '?')}.")
            }
            if (!signosValidos(datos.signos, criterios)) add("Hay parámetros de salud simulados incompletos o fuera de rango.")
            CHECKLIST.forEachIndexed { indice, item ->
                if (item.critico && datos.estados.getOrNull(indice) != Estado.CUMPLE) {
                    val estado = datos.estados.getOrNull(indice) ?: Estado.PENDIENTE
                    add("${item.nombre}: ${estado.texto}. Debe marcarse Cumple.")
                }
            }
            EquipoEvidencia.entries.filterNot { it in datos.equiposConFoto }.forEach {
                add("Falta evidencia obligatoria: ${it.texto}.")
            }
        }
        val observaciones = buildList {
            if (PREGUNTAS_SALUD.first() in datos.alertasEncuesta) {
                add("La encuesta preventiva reporta descanso inferior a seis horas.")
            }
            CHECKLIST.forEachIndexed { indice, item ->
                val estado = datos.estados.getOrNull(indice) ?: Estado.PENDIENTE
                if (!item.critico && estado in estadosPorRevisar) {
                    add("${item.nombre}: ${estado.texto}.")
                }
            }
            if (datos.observaciones.isBlank() &&
                datos.estados.any { it == Estado.OBSERVADO || it == Estado.NO_CUMPLE }
            ) add("Describe lo observado antes de revisar el registro.")
        }
        val resultado = when {
            bloqueos.isNotEmpty() -> Resultado.REQUIERE_REVISION
            observaciones.isNotEmpty() -> Resultado.OBSERVADO
            else -> Resultado.CUMPLE
        }
        return Evaluacion(resultado, bloqueos, observaciones)
    }

    private fun signosValidos(signos: SignosSimulados, criterios: CriteriosSimulados): Boolean =
        signos.sistolica in criterios.sistolica &&
            signos.diastolica in criterios.diastolica &&
            signos.saturacion in criterios.saturacion &&
            signos.temperatura?.let { it.isFinite() && it in criterios.temperatura } == true &&
            signos.frecuenciaCardiaca in criterios.frecuenciaCardiaca &&
            signos.glicemia in criterios.glicemia

    private operator fun IntRange.contains(valor: Int?): Boolean =
        valor != null && valor in this

    private val estadosPorRevisar = setOf(Estado.PENDIENTE, Estado.NO_CUMPLE, Estado.OBSERVADO)
}
