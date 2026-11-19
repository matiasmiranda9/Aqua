package cl.duoc.aquacheck.domain

import cl.duoc.aquacheck.model.Bitacora

data class MedicionesInmersion(
    val profundidad: Double,
    val tiempoFondo: Int,
    val descenso: Double,
    val ascenso: Double
)

object ReglasBitacora {
    fun mediciones(profundidad: String, tiempo: String, descenso: String, ascenso: String): MedicionesInmersion? {
        val profundidadValida = numero(profundidad)?.takeIf { it > 0 } ?: return null
        val tiempoValido = tiempo.trim().toIntOrNull()?.takeIf { it > 0 } ?: return null
        val descensoValido = numero(descenso)?.takeIf { it >= 0 } ?: return null
        val ascensoValido = numero(ascenso)?.takeIf { it >= 0 } ?: return null
        return MedicionesInmersion(profundidadValida, tiempoValido, descensoValido, ascensoValido)
    }

    fun alertas(descenso: Double, ascenso: Double): List<String> = buildList {
        if (descenso > 24) add("Descenso superior a 24 m/min ($descenso m/min registrado).")
        if (ascenso > 9) add("Ascenso superior a 9 m/min ($ascenso m/min registrado).")
    }

    fun alertas(bitacora: Bitacora): List<String> = alertas(bitacora.descenso, bitacora.ascenso)

    private fun numero(valor: String): Double? =
        valor.trim().replace(',', '.').toDoubleOrNull()?.takeIf(Double::isFinite)
}
