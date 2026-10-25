package cl.duoc.aquacheck.model

// Estado de cada ítem del checklist. PENDIENTE es el valor inicial hasta que el supervisor lo evalúa.
enum class Estado(val texto: String) {
    PENDIENTE("Pendiente"),
    CUMPLE("Cumple"),
    NO_CUMPLE("No cumple"),
    NO_APLICA("No aplica"),
    OBSERVADO("Observado")
}

// Resultado preliminar del pre-chequeo (el "semáforo" final).
enum class Resultado(val texto: String) {
    CUMPLE("Cumple"),
    OBSERVADO("Observado"),
    REQUIERE_REVISION("Requiere revisión")
}

// Nivel de los parámetros de salud (ficticios).
enum class NivelSalud(val texto: String) {
    NORMAL("Normal"),
    ATENCION("Atención"),
    CRITICO("Crítico")
}

// Quien registra el pre-chequeo y quien solo revisa el resultado.
enum class Rol { SUPERVISOR, JEFE }