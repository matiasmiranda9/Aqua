package cl.duoc.aquacheck.domain

import cl.duoc.aquacheck.model.FichaBuzo

/** Rangos de profundidad de una faena. Sobre 20 m se exige evidencia del equipo de seguridad. */
enum class RangoProfundidad(val texto: String, val maxMetros: Int) {
    R1_10("1-10 m", 10),
    R11_20("11-20 m", 20),
    R21_30("21-30 m", 30),
    R31_40("31-40 m", 40);

    val exigeEvidenciaSeguridad: Boolean get() = maxMetros > UMBRAL_EVIDENCIA_METROS

    companion object {
        const val UMBRAL_EVIDENCIA_METROS = 20

        fun desdeNombre(nombre: String?): RangoProfundidad? = entries.firstOrNull { it.name == nombre }
    }
}

/** Regla de descanso: un buzo que participó en una inmersión no puede volver a sumergirse durante 24 horas. */
object Descanso {
    const val HORAS = 24
    private const val MS_POR_HORA = 3_600_000L
    private const val MS_POR_MINUTO = 60_000L

    /** Minutos que faltan para cumplir el descanso; 0 si ya puede volver o no hay inmersión previa. */
    fun restanteMinutos(ultimaInmersionMillis: Long?, ahoraMillis: Long): Long {
        if (ultimaInmersionMillis == null || ultimaInmersionMillis <= 0) return 0
        val transcurrido = ahoraMillis - ultimaInmersionMillis
        if (transcurrido < 0) return HORAS * 60L
        val restanteMs = HORAS * MS_POR_HORA - transcurrido
        return if (restanteMs <= 0) 0 else (restanteMs + MS_POR_MINUTO - 1) / MS_POR_MINUTO
    }

    fun texto(minutos: Long): String = "${minutos / 60} h ${minutos % 60} min"
}

data class SugerenciaPuerto(val cerrado: Boolean, val detalle: String)

/**
 * Estado simulado de la Capitanía de Puerto. Se propone a partir del clima de Calbuco (Open-Meteo)
 * y el supervisor puede confirmarlo o corregirlo. No es una autorización real.
 */
object PuertoCapitania {
    const val RAFAGAS_CIERRE_KMH = 50.0
    private val codigosTormenta = setOf(95, 96, 99)

    fun sugerir(rafagasKmh: Double, codigoClima: Int): SugerenciaPuerto {
        val rafagas = rafagasKmh.toInt()
        return when {
            codigoClima in codigosTormenta ->
                SugerenciaPuerto(true, "Cierre sugerido: tormenta en Calbuco (ráfagas de $rafagas km/h).")
            rafagasKmh >= RAFAGAS_CIERRE_KMH ->
                SugerenciaPuerto(true, "Cierre sugerido: ráfagas de $rafagas km/h (límite ${RAFAGAS_CIERRE_KMH.toInt()} km/h).")
            else -> SugerenciaPuerto(false, "Condiciones aptas según el clima: ráfagas de $rafagas km/h.")
        }
    }
}

/** Condiciones para asignar un buzo a una faena de un centro. */
object Elegibilidad {
    fun motivos(ficha: FichaBuzo, centroId: String, centroNombre: String): List<String> = buildList {
        if (ficha.puntajeEscuela == null) add("El buzo no tiene puntaje o grado de la escuela de buceo.")
        if (!ficha.habilitado) add("El buzo no está habilitado para realizar faenas.")
        if (centroId !in ficha.centrosIds) add("El buzo no está asociado al centro $centroNombre.")
    }
}
