package cl.duoc.aquacheck.data.sync

import android.content.Context
import android.net.Uri
import cl.duoc.aquacheck.data.FaseFaena
import cl.duoc.aquacheck.model.Bitacora
import cl.duoc.aquacheck.model.CatalogoSimulado
import cl.duoc.aquacheck.model.EquipoEvidencia
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.EvidenciaEquipo
import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.model.Rol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.UUID

internal class FotosSincronizadas(context: Context, private val api: AquaApi) {
    private val archivos = File(context.filesDir, "evidencias_remotas")
    private val resolver = context.contentResolver

    suspend fun codificar(evidencia: EvidenciaEquipo): String = withContext(Dispatchers.IO) {
        try {
            val contenido = resolver.openInputStream(Uri.parse(evidencia.ruta))?.use { origen ->
                ByteArrayOutputStream().also { salida -> origen.copiarLimitado(salida::write) }.toByteArray()
            } ?: throw EvidenciaInaccesible("No se encontró la foto de ${evidencia.equipo.texto}.")
            Base64.getEncoder().encodeToString(contenido)
        } catch (error: IOException) {
            throw EvidenciaInaccesible("No se pudo leer la foto de ${evidencia.equipo.texto}. ${error.message.orEmpty()}")
        } catch (_: SecurityException) {
            throw EvidenciaInaccesible("El dispositivo no tiene acceso a la foto de ${evidencia.equipo.texto}.")
        }
    }

    suspend fun descargar(
        id: String,
        evidencia: EvidenciaRemota,
        autorizacion: String
    ): String = withContext(Dispatchers.IO) {
        if (!archivos.exists() && !archivos.mkdirs()) throw IOException("No hay carpeta de evidencias")
        val archivoId = UUID.nameUUIDFromBytes(
            "$id|${evidencia.equipo}|${evidencia.capturadaEn}".toByteArray(Charsets.UTF_8)
        )
        val destino = File(archivos, archivoId.toString())
        if (!destino.isFile) {
            val temporal = File.createTempFile("evidencia-", ".tmp", archivos)
            try {
                api.evidencia(autorizacion, id, evidencia.equipo, evidencia.capturadaEn).use { respuesta ->
                    respuesta.byteStream().use { fuente ->
                        temporal.outputStream().use { salida -> fuente.copiarLimitado(salida::write) }
                    }
                }
                if (!temporal.renameTo(destino)) throw IOException("No se pudo conservar la evidencia")
            } finally {
                temporal.delete()
            }
        }
        Uri.fromFile(destino).toString()
    }

    private fun InputStream.copiarLimitado(escribir: (ByteArray, Int, Int) -> Unit) {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val leidos = read(buffer)
            if (leidos < 0) break
            total += leidos
            if (total > MAXIMO_BYTES) throw IOException("El máximo es 5 MB.")
            escribir(buffer, 0, leidos)
        }
        if (total == 0) throw IOException("La imagen está vacía.")
    }

    private companion object {
        const val MAXIMO_BYTES = 5 * 1024 * 1024
    }
}

internal class EvidenciaInaccesible(mensaje: String) : Exception(mensaje)

internal fun PreChequeo.datosRemotos(
    fotosRemotas: List<EvidenciaRemota>,
    bitacora: Bitacora? = null
) = DatosRemotos(
    faenaId = faenaId,
    centro = centro,
    buzo = buzo,
    buzoId = buzoId,
    supervisor = supervisor,
    fecha = fechaEpochMillis.takeIf { it > 0 }?.let { Instant.ofEpochMilli(it).toString() } ?: fecha,
    estados = estados.map(Estado::name),
    observaciones = observaciones,
    edad = edad,
    imc = imc,
    examenVigente = examenVigente,
    puntajeCalbuco = puntajeCalbuco,
    testEsfuerzoVigente = testEsfuerzoVigente,
    encuestaRespondida = encuestaRespondida,
    sistolica = sistolica,
    diastolica = diastolica,
    saturacion = saturacion,
    temperatura = temperatura,
    frecuenciaCardiaca = frecuenciaCardiaca,
    glicemia = glicemia,
    alertasEncuesta = alertasEncuesta,
    evidencias = fotosRemotas,
    bitacora = bitacora?.remota(),
    rangoProfundidad = rangoProfundidad,
    emergenciaId = emergenciaId,
    emergenciaListo = emergenciaListo,
    puertoCerrado = puertoCerrado,
    puertoOrigen = puertoOrigen
)

internal fun EvidenciaEquipo.remota(base64: String?) = EvidenciaRemota(
    equipo = equipo.name,
    capturadaEn = Instant.ofEpochMilli(fechaEpochMillis).toString(),
    responsable = responsable,
    estado = estado.name,
    observaciones = observacion,
    imagenBase64 = base64
)

private fun Bitacora.remota() = BitacoraRemota(
    profundidad = profundidad,
    tiempoFondo = tiempoFondo,
    velocidadDescenso = descenso,
    velocidadAscenso = ascenso,
    origen = origen,
    observaciones = observaciones,
    fecha = Instant.ofEpochMilli(fechaEpochMillis).toString(),
    buzo = buzo,
    responsable = responsable
)

internal fun EvidenciaRemota.local(ruta: String, referencia: String?) = EvidenciaEquipo(
    equipo = EquipoEvidencia.valueOf(equipo),
    ruta = ruta,
    fechaEpochMillis = capturadaEn.epochMillis(),
    responsable = responsable.orEmpty(),
    estado = Estado.entries.firstOrNull { it.name == estado } ?: Estado.PENDIENTE,
    rutaReferencia = referencia,
    observacion = observaciones.orEmpty()
)

internal fun RegistroRemoto.local(id: Int, evidencias: List<EvidenciaEquipo>): PreChequeo {
    val fechaEpoch = payload.fecha.epochMillis()
    val fechaLocal = if (fechaEpoch > 0) {
        LocalDateTime.ofInstant(Instant.ofEpochMilli(fechaEpoch), ZoneId.systemDefault()).format(formatoFecha)
    } else payload.fecha.orEmpty()
    return PreChequeo(
        id = id,
        centro = payload.centro.orEmpty(),
        buzo = payload.buzo.orEmpty(),
        supervisor = payload.supervisor.orEmpty(),
        fecha = fechaLocal,
        estados = payload.estados.orEmpty().map { estado ->
            Estado.entries.firstOrNull { it.name == estado } ?: Estado.PENDIENTE
        },
        observaciones = payload.observaciones.orEmpty(),
        fotos = emptyList(),
        sistolica = payload.sistolica,
        diastolica = payload.diastolica,
        saturacion = payload.saturacion,
        temperatura = payload.temperatura,
        frecuenciaCardiaca = payload.frecuenciaCardiaca,
        glicemia = payload.glicemia,
        alertasEncuesta = payload.alertasEncuesta.orEmpty(),
        resultado = Resultado.valueOf(semaforo),
        faenaId = payload.faenaId.orEmpty(),
        buzoId = payload.buzoId.orEmpty(),
        edad = payload.edad,
        imc = payload.imc,
        examenVigente = payload.examenVigente,
        puntajeCalbuco = payload.puntajeCalbuco,
        testEsfuerzoVigente = payload.testEsfuerzoVigente,
        encuestaRespondida = payload.encuestaRespondida,
        fechaEpochMillis = fechaEpoch,
        motivos = motivos.orEmpty(),
        evidencias = evidencias,
        cerrado = fase() in fasesAprobadas,
        rolResponsable = Rol.entries.firstOrNull { it.name.equals(registradoPor, ignoreCase = true) } ?: Rol.SUPERVISOR,
        rangoProfundidad = payload.rangoProfundidad.orEmpty(),
        emergenciaId = payload.emergenciaId.orEmpty(),
        emergencia = CatalogoSimulado.buzos.firstOrNull { it.id == payload.emergenciaId }?.nombre.orEmpty(),
        emergenciaListo = payload.emergenciaListo ?: false,
        puertoCerrado = payload.puertoCerrado ?: false,
        puertoOrigen = payload.puertoOrigen.orEmpty()
    )
}

internal fun RegistroRemoto.fase(): FaseFaena = FaseFaena.valueOf(phase)

internal fun RegistroRemoto.bitacoraLocal(id: Int): Bitacora? {
    val datos = payload.bitacora ?: return null
    val revisadas = alertas.orEmpty().filter { it.tipo == "DESCENSO" || it.tipo == "ASCENSO" }
    val ultima = if (revisadas.all { it.revisada }) revisadas.maxByOrNull { it.revisadaEn.epochMillis() } else null
    return Bitacora(
        preChequeoId = id.toString(),
        faenaId = payload.faenaId.orEmpty(),
        buzo = datos.buzo.orEmpty(),
        fechaEpochMillis = datos.fecha.epochMillis(),
        profundidad = datos.profundidad,
        tiempoFondo = datos.tiempoFondo,
        descenso = datos.velocidadDescenso,
        ascenso = datos.velocidadAscenso,
        origen = datos.origen.orEmpty(),
        observaciones = datos.observaciones.orEmpty(),
        responsable = nombreDemo(datos.responsable.orEmpty()),
        revisadaPor = ultima?.revisadaPor?.let(::nombreDemo),
        revisionEpochMillis = ultima?.revisadaEn?.epochMillis()
    )
}

internal fun nombreDemo(usuario: String): String = when (usuario) {
    "supervisor" -> "Juan Pérez"
    "jefe" -> "Carlos Gómez"
    "buzo" -> "Miguel Soto"
    else -> usuario
}

internal fun String?.epochMillis(): Long =
    this?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrElse { _ -> it.toLongOrNull() ?: 0 } } ?: 0

private val formatoFecha = DateTimeFormatter.ofPattern("dd-MM-uuuu HH:mm")

internal val fasesAprobadas = setOf(FaseFaena.APROBADA, FaseFaena.EN_CURSO, FaseFaena.FINALIZADA)
