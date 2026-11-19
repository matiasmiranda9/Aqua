package cl.duoc.aquacheck.model

data class CentroCultivo(val id: String, val nombre: String)

data class FaenaCatalogo(val id: String, val centroId: String, val nombre: String)

data class FichaBuzo(val id: String, val nombre: String, val edad: Int)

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
        FichaBuzo("bz-01", "Alicia Rojas", 34),
        FichaBuzo("bz-02", "Martín Soto", 48),
        FichaBuzo("bz-03", "Daniela Lagos", 41)
    )
)
