package cl.duoc.aquacheck.ui.screens

import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.weather.ClimaCalbuco
import cl.duoc.aquacheck.weather.ConsultaClima
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal val zonaDashboard: ZoneId = ZoneId.of("America/Santiago")
private val formatoFechaPrevia = DateTimeFormatter.ofPattern("dd-MM-uuuu HH:mm")
private val localeClima = Locale.forLanguageTag("es-CL")
private val formatoHoraClima = DateTimeFormatter.ofPattern("dd-MM HH:mm")

internal data class DiaDashboard(val fecha: LocalDate, val cantidad: Int)

internal data class ResumenDashboard(
    val total: Int,
    val faenas: Int,
    val verdes: Int,
    val amarillos: Int,
    val rojos: Int,
    val semana: List<DiaDashboard>
)

internal fun resumenDashboard(registros: List<PreChequeo>, hoy: LocalDate): ResumenDashboard {
    val porResultado = registros.groupingBy { it.resultado }.eachCount()
    val porDia = registros.mapNotNull { registro ->
        if (registro.fechaEpochMillis > 0) {
            Instant.ofEpochMilli(registro.fechaEpochMillis).atZone(zonaDashboard).toLocalDate()
        } else {
            runCatching {
                LocalDateTime.parse(registro.fecha, formatoFechaPrevia).toLocalDate()
            }.getOrNull()
        }
    }.groupingBy { it }.eachCount()
    return ResumenDashboard(
        total = registros.size,
        faenas = registros.map { it.faenaId }.filter { it.isNotBlank() }.toSet().size,
        verdes = porResultado[Resultado.CUMPLE] ?: 0,
        amarillos = porResultado[Resultado.OBSERVADO] ?: 0,
        rojos = porResultado[Resultado.REQUIERE_REVISION] ?: 0,
        semana = (6 downTo 0).map { dias ->
            val fecha = hoy.minusDays(dias.toLong())
            DiaDashboard(fecha, porDia[fecha] ?: 0)
        }
    )
}

/** Texto del panel de clima. Es información contextual: nunca interviene en el semáforo. */
internal data class TextoClima(val titulo: String, val detalle: String?, val fuente: String)

internal fun textoClima(clima: ClimaCalbuco?, consulta: ConsultaClima, enLinea: Boolean): TextoClima {
    if (clima == null) {
        return when (consulta) {
            ConsultaClima.ACTUALIZANDO -> TextoClima("Consultando clima…", null, "Open-Meteo")
            ConsultaClima.ERROR -> TextoClima("Clima no disponible", null, "No se pudo consultar el servicio externo")
            else -> TextoClima(
                "Sin datos meteorológicos",
                null,
                if (enLinea) "Pulsa Actualizar para consultar" else "Modo offline · sin datos guardados"
            )
        }
    }
    val hora = clima.horaLocal.format(formatoHoraClima)
    val fuente = when {
        consulta == ConsultaClima.ACTUALIZANDO -> "Actualizando…"
        consulta == ConsultaClima.ERROR -> "No se pudo actualizar · último dato guardado $hora"
        !enLinea -> "Modo offline · último dato guardado $hora"
        else -> "Open-Meteo · $hora"
    }
    return TextoClima(
        titulo = String.format(localeClima, "%.1f °C · %s", clima.temperatura, clima.condicion),
        detalle = String.format(localeClima, "Viento %.0f km/h · ráfagas %.0f km/h", clima.viento, clima.rafagas),
        fuente = fuente
    )
}
