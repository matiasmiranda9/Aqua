package cl.duoc.aquacheck.ui.screens

import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.Resultado
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal val zonaDashboard: ZoneId = ZoneId.of("America/Santiago")
private val formatoFechaPrevia = DateTimeFormatter.ofPattern("dd-MM-uuuu HH:mm")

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
