package cl.duoc.aquacheck.model

enum class EquipoEvidencia(val texto: String) {
    AIRE("Maleta de suministro de aire"),
    FILTROS("Filtros del compresor"),
    ALETAS("Aletas"),
    CENSUS("Dispositivo Census")
}

data class EvidenciaEquipo(
    val equipo: EquipoEvidencia,
    val ruta: String,
    val fechaEpochMillis: Long,
    val responsable: String,
    val estado: Estado,
    val rutaReferencia: String? = null,
    val observacion: String = ""
)
