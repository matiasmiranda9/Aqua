package cl.duoc.aquacheck.model

data class CentroCultivo(val id: String, val nombre: String)

data class FaenaCatalogo(val id: String, val centroId: String, val nombre: String)

data class DocumentoBuzo(val nombre: String, val detalle: String)

/** Ficha simulada del buzo: grado de escuela, habilitación, centros asociados y carpeta documental. */
data class FichaBuzo(
    val id: String,
    val nombre: String,
    val edad: Int,
    val puntajeEscuela: Int? = null,
    val habilitado: Boolean = false,
    val centrosIds: List<String> = emptyList(),
    val documentos: List<DocumentoBuzo> = emptyList()
)

data class CatalogoFaenas(
    val centros: List<CentroCultivo>,
    val faenas: List<FaenaCatalogo>,
    val buzos: List<FichaBuzo>
)

val CatalogoSimulado = CatalogoFaenas(
    centros = listOf(
        CentroCultivo("calbuco", "Centro Calbuco"),
        CentroCultivo("quemchi", "Centro Quemchi"),
        CentroCultivo("quinchao", "Centro Quinchao")
    ),
    faenas = listOf(
        FaenaCatalogo("fc-101", "calbuco", "Inspección de fondeos"),
        FaenaCatalogo("fq-202", "quemchi", "Revisión de redes"),
        FaenaCatalogo("fch-303", "quinchao", "Mantención de líneas")
    ),
    buzos = listOf(
        FichaBuzo(
            "bz-01", "Alicia Rojas", 34, puntajeEscuela = 85, habilitado = true,
            centrosIds = listOf("calbuco", "quemchi"),
            documentos = listOf(
                DocumentoBuzo("AST 2026 (simulado)", "Análisis seguro de trabajo firmado"),
                DocumentoBuzo("Examen preocupacional (simulado)", "Vigente"),
                DocumentoBuzo("Antecedentes médicos (simulados)", "Sin observaciones")
            )
        ),
        FichaBuzo(
            "bz-02", "Martín Soto", 48, puntajeEscuela = 78, habilitado = true,
            centrosIds = listOf("calbuco", "quinchao"),
            documentos = listOf(
                DocumentoBuzo("AST 2026 (simulado)", "Análisis seguro de trabajo firmado"),
                DocumentoBuzo("Examen preocupacional (simulado)", "Vigente"),
                DocumentoBuzo("Antecedentes médicos (simulados)", "Requiere test de esfuerzo vigente")
            )
        ),
        FichaBuzo(
            "bz-03", "Daniela Lagos", 41, puntajeEscuela = 72, habilitado = false,
            centrosIds = listOf("quemchi"),
            documentos = listOf(
                DocumentoBuzo("AST 2026 (simulado)", "Pendiente de firma"),
                DocumentoBuzo("Examen preocupacional (simulado)", "Vencido"),
                DocumentoBuzo("Antecedentes médicos (simulados)", "En revisión")
            )
        )
    )
)
