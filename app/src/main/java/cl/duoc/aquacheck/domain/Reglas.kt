package cl.duoc.aquacheck.domain

import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.NivelSalud
import cl.duoc.aquacheck.model.Resultado

object Reglas {
    // Incorporamos temp, fc y glicemia a las validaciones (umbrales ficticios académicos)
    fun nivelSalud(
        sistolica: Int, diastolica: Int, saturacion: Int,
        temperatura: Double, fc: Int, glicemia: Int, alertas: Int
    ) = when {
        saturacion < 92 || sistolica >= 160 || diastolica >= 100 || temperatura > 38.5 || temperatura < 35.0 || fc > 120 || glicemia > 200 || glicemia < 70 -> NivelSalud.CRITICO
        saturacion < 95 || sistolica >= 140 || diastolica >= 90 || temperatura > 37.5 || fc > 100 || glicemia > 140 || alertas > 0 -> NivelSalud.ATENCION
        else -> NivelSalud.NORMAL
    }

    fun resultado(estados: List<Estado>, salud: NivelSalud): Resultado {
        val criticoFalla = CHECKLIST.zip(estados).any { (item, e) -> item.critico && e == Estado.NO_CUMPLE }
        val hayObservacion = estados.any { it == Estado.NO_CUMPLE || it == Estado.OBSERVADO }

        return when {
            criticoFalla || salud == NivelSalud.CRITICO -> Resultado.REQUIERE_REVISION
            hayObservacion || salud == NivelSalud.ATENCION -> Resultado.OBSERVADO
            else -> Resultado.CUMPLE
        }
    }
}