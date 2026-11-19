package cl.duoc.aquacheck.model

enum class Estado(val texto: String) {
    PENDIENTE("Pendiente"),
    CUMPLE("Cumple"),
    NO_CUMPLE("No cumple"),
    NO_APLICA("No aplica"),
    OBSERVADO("Observado")
}

enum class Resultado(val texto: String) {
    CUMPLE("Verde · Criterios completos"),
    OBSERVADO("Amarillo · Revisión requerida"),
    REQUIERE_REVISION("Rojo · Faena bloqueada")
}

enum class Rol { SUPERVISOR, JEFE, BUZO }
