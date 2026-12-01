package cl.duoc.aquacheck.report

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import cl.duoc.aquacheck.domain.ReglasBitacora
import cl.duoc.aquacheck.model.Bitacora
import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.PreChequeo
import java.io.File
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Informe PDF de una faena. Se dibuja con la API nativa PdfDocument (sin librerías externas),
 * escribiendo texto con salto de línea manual y miniaturas de las evidencias.
 */
object InformePdf {
    private const val ANCHO = 595
    private const val ALTO = 842
    private const val MARGEN = 40f
    private const val PIE = 40f

    fun nombreArchivo(registro: PreChequeo): String {
        val base = (registro.faenaId.ifBlank { "registro" } + "_" + registro.id)
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
        return "Informe_AquaCheck_$base.pdf"
    }

    /** Escribe el PDF en [salida]. No cierra el stream. */
    fun escribir(contexto: Context, registro: PreChequeo, bitacora: Bitacora?, salida: OutputStream) {
        val doc = PdfDocument()
        val pintor = Escritor(contexto, doc)
        try {
            pintor.contenido(registro, bitacora)
            pintor.terminar()
            doc.writeTo(salida)
        } finally {
            doc.close()
        }
    }

    /** Genera el PDF en la caché y devuelve un URI compartible mediante FileProvider. */
    fun archivoCompartible(contexto: Context, registro: PreChequeo, bitacora: Bitacora?): Uri {
        val carpeta = File(contexto.cacheDir, "informes").apply { mkdirs() }
        val archivo = File(carpeta, nombreArchivo(registro))
        archivo.outputStream().use { escribir(contexto, registro, bitacora, it) }
        return FileProvider.getUriForFile(contexto, "${contexto.packageName}.fileprovider", archivo)
    }

    private val formatoFecha = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm", Locale.forLanguageTag("es-CL"))
    private fun fecha(millis: Long) = if (millis <= 0) "Fecha histórica"
    else Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(formatoFecha)

    private class Escritor(private val contexto: Context, private val doc: PdfDocument) {
        private var pagina: PdfDocument.Page? = null
        private var numero = 0
        private var y = MARGEN

        private val normal = Paint().apply { textSize = 11f; color = Color.BLACK; isAntiAlias = true }
        private val negrita = Paint(normal).apply { typeface = Typeface.DEFAULT_BOLD }
        private val pTitulo = Paint(normal).apply { typeface = Typeface.DEFAULT_BOLD; textSize = 18f }
        private val seccion = Paint(normal).apply {
            typeface = Typeface.DEFAULT_BOLD; textSize = 13f; color = Color.rgb(0, 80, 120)
        }
        private val pie = Paint(normal).apply { textSize = 9f; color = Color.DKGRAY }
        private val ancho get() = ANCHO - 2 * MARGEN

        private fun nuevaPagina() {
            cerrarPagina()
            numero++
            pagina = doc.startPage(PdfDocument.PageInfo.Builder(ANCHO, ALTO, numero).create())
            y = MARGEN
        }

        private fun cerrarPagina() {
            val p = pagina ?: return
            p.canvas.drawText(
                "AquaCheck Buceo · Simulación académica, no reemplaza a un supervisor ni a personal médico · Página $numero",
                MARGEN, ALTO - 20f, pie
            )
            doc.finishPage(p)
            pagina = null
        }

        fun terminar() = cerrarPagina()

        private fun asegurar(alto: Float) {
            if (pagina == null || y + alto > ALTO - PIE) nuevaPagina()
        }

        private fun lineas(texto: String, pintor: Paint, anchoMax: Float): List<String> {
            val salida = mutableListOf<String>()
            for (parrafo in texto.split("\n")) {
                var resto = parrafo
                if (resto.isEmpty()) { salida += ""; continue }
                while (resto.isNotEmpty()) {
                    val n = pintor.breakText(resto, true, anchoMax, null).coerceAtLeast(1)
                    var corte = n
                    if (n < resto.length) {
                        val espacio = resto.lastIndexOf(' ', n)
                        if (espacio > 0) corte = espacio
                    }
                    salida += resto.substring(0, corte).trimEnd()
                    resto = resto.substring(corte).trimStart()
                }
            }
            return salida
        }

        private fun texto(t: String, pintor: Paint = normal, sangria: Float = 0f) {
            val alto = pintor.textSize + 4f
            for (l in lineas(t, pintor, ancho - sangria)) {
                asegurar(alto)
                pagina!!.canvas.drawText(l, MARGEN + sangria, y + pintor.textSize, pintor)
                y += alto
            }
        }

        private fun titulo(t: String) {
            asegurar(40f)
            y += 8f
            texto(t, seccion)
            pagina!!.canvas.drawLine(MARGEN, y, ANCHO - MARGEN, y, pie)
            y += 4f
        }

        private fun miniatura(ruta: String): Bitmap? = try {
            val uri = Uri.parse(ruta)
            val abrir = {
                when {
                    ruta.startsWith("content://") -> contexto.contentResolver.openInputStream(uri)
                    ruta.startsWith("file://") -> File(requireNotNull(uri.path)).inputStream()
                    else -> File(ruta).inputStream()
                }
            }
            val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            abrir()?.use { BitmapFactory.decodeStream(it, null, limites) }
            if (limites.outWidth <= 0 || limites.outHeight <= 0) null
            else {
                val opciones = BitmapFactory.Options().apply {
                    while (maxOf(limites.outWidth, limites.outHeight) / (inSampleSize.coerceAtLeast(1)) > 800) {
                        inSampleSize = inSampleSize.coerceAtLeast(1) * 2
                    }
                }
                abrir()?.use { BitmapFactory.decodeStream(it, null, opciones) }
            }
        } catch (_: Exception) {
            null
        }

        fun contenido(r: PreChequeo, b: Bitacora?) {
            nuevaPagina()
            texto("Informe de faena · AquaCheck Buceo", pTitulo)
            y += 6f
            texto("Resultado: ${r.resultado.texto}", negrita)
            texto("Generado: ${fecha(System.currentTimeMillis())}")

            titulo("Faena")
            texto("Centro: ${r.centro}")
            texto("Faena: ${r.faenaId.ifBlank { "sin código" }}")
            texto("Fecha del prechequeo: ${r.fecha}")
            texto("Responsable: ${r.supervisor} (${r.rolResponsable.name.lowercase()})")
            texto("Rango de profundidad: ${r.rangoProfundidad.ifBlank { "sin registrar" }}")

            titulo("Buzos")
            texto("Buzo principal: ${r.buzo}" + if (r.edad != null) " · ${r.edad} años" else "")
            if (r.emergencia.isNotBlank()) {
                texto("Buzo de emergencia: ${r.emergencia} · " + if (r.emergenciaListo) "disponible y con equipo listo" else "NO está listo")
            } else texto("Buzo de emergencia: sin designar")

            titulo("Capitanía de Puerto")
            texto("Estado del puerto: " + if (r.puertoCerrado) "CERRADO (faena bloqueada)" else "Abierto")
            if (r.puertoOrigen.isNotBlank()) texto("Origen del dato: ${r.puertoOrigen}")

            titulo("Checklist de seguridad")
            CHECKLIST.zip(r.estados).forEach { (item, estado) -> texto("• ${item.nombre}: ${estado.texto}", sangria = 6f) }
            if (r.observaciones.isNotBlank()) {
                texto("Observaciones:", negrita)
                texto(r.observaciones, sangria = 6f)
            }

            titulo("Motivos y alertas de la evaluación")
            if (r.motivos.isEmpty() && r.alertasEncuesta.isEmpty()) texto("Sin motivos de bloqueo ni observaciones.")
            r.motivos.forEach { texto("• $it", sangria = 6f) }
            r.alertasEncuesta.forEach { texto("• Encuesta: $it", sangria = 6f) }

            titulo("Bitácora post-inmersión")
            if (b == null) texto("Aún no se registra la bitácora.") else {
                texto("Fecha: ${fecha(b.fechaEpochMillis)} · Registró: ${b.responsable}")
                texto("Profundidad: ${b.profundidad} m · Tiempo de fondo: ${b.tiempoFondo} min")
                texto("Descenso: ${b.descenso} m/min · Ascenso: ${b.ascenso} m/min · Origen: ${b.origen}")
                if (b.observaciones.isNotBlank()) texto("Observaciones: ${b.observaciones}")
                val alertas = ReglasBitacora.alertas(b)
                if (alertas.isEmpty()) texto("Sin alertas de velocidad.")
                alertas.forEach { texto("ALERTA: $it", negrita, 6f) }
                b.revisadaPor?.let { texto("Revisada por: $it") }
            }

            titulo("Evidencias fotográficas")
            if (r.evidencias.isEmpty()) texto("Sin evidencias registradas.")
            r.evidencias.forEach { e ->
                texto("${e.equipo.texto} · ${e.estado.texto} · ${fecha(e.fechaEpochMillis)} · ${e.responsable}", negrita)
                if (e.observacion.isNotBlank()) texto(e.observacion, sangria = 6f)
                val bmp = miniatura(e.ruta)
                if (bmp == null) texto("(imagen no disponible en este dispositivo)", sangria = 6f)
                else {
                    val escala = minOf(220f / bmp.width, 160f / bmp.height, 1f)
                    val w = bmp.width * escala
                    val h = bmp.height * escala
                    asegurar(h + 8f)
                    pagina!!.canvas.drawBitmap(
                        Bitmap.createScaledBitmap(bmp, w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1), true),
                        MARGEN + 6f, y, null
                    )
                    y += h + 8f
                    bmp.recycle()
                }
            }
        }
    }
}
