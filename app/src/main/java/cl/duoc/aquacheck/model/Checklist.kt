package cl.duoc.aquacheck.model

data class ItemChequeo(
    val nombre: String,
    val critico: Boolean,
    val evidencia: EquipoEvidencia? = null
)

val CHECKLIST = listOf(
    ItemChequeo("Máscara facial con comunicaciones", true),
    ItemChequeo("Umbilical de aire y comunicaciones", true),
    ItemChequeo("Compresor y filtros operativos", true, EquipoEvidencia.FILTROS),
    ItemChequeo("Dispositivo de control Census", true, EquipoEvidencia.CENSUS),
    ItemChequeo("Buzo de emergencia equipado", true),
    ItemChequeo("Análisis seguro de trabajo", false),
    ItemChequeo("Condiciones del entorno", false),
    ItemChequeo("Maleta de suministro de aire", true, EquipoEvidencia.AIRE),
    ItemChequeo("Aletas", true, EquipoEvidencia.ALETAS)
)

val PREGUNTAS_SALUD = listOf(
    "¿Durmió menos de 6 horas?",
    "¿Presenta resfrío o dolor de oídos?",
    "¿Consumió alcohol o drogas en las últimas 24 hrs?"
)
