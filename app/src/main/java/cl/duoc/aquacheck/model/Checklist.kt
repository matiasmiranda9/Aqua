package cl.duoc.aquacheck.model

class ItemChequeo(val nombre: String, val critico: Boolean)

// Checklist basado en el estándar DPR-24 y equipamiento de buceo
val CHECKLIST = listOf(
    ItemChequeo("Máscara facial con comunicaciones", true),
    ItemChequeo("Umbilical (Aire + Comunicaciones)", true),
    ItemChequeo("Compresor y filtros Kaeser operativos", true),
    ItemChequeo("Dispositivo de control (profundímetro/reloj)", true),
    ItemChequeo("Buzo de emergencia equipado", true),
    ItemChequeo("AST (Análisis Seguro de Trabajo) planificado", false),
    ItemChequeo("Condiciones del entorno (clima, corrientes)", false)
)

val PREGUNTAS_SALUD = listOf(
    "¿Durmió menos de 6 horas?",
    "¿Presenta resfrío o dolor de oídos?",
    "¿Consumió alcohol o drogas en las últimas 24 hrs?"
)