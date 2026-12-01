package cl.duoc.aquacheck.model

enum class Estado(val texto: String) {
    PENDIENTE("Pendiente"),
    CUMPLE("Cumple"),
    NO_CUMPLE("No cumple"),
    NO_APLICA("No aplica"),
    OBSERVADO("Observado")
}

enum class Resultado(val texto: String) {
    CUMPLE("Verde · Aprobada para revisión"),
    OBSERVADO("Amarillo · Observada"),
    REQUIERE_REVISION("Rojo · Bloqueada")
}

enum class Rol { SUPERVISOR, JEFE, BUZO }
