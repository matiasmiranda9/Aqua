package cl.duoc.aquacheck.data

import android.content.Context
import androidx.room.withTransaction
import cl.duoc.aquacheck.data.sync.AquaApi
import cl.duoc.aquacheck.data.sync.AquaApiFactory
import cl.duoc.aquacheck.data.sync.EvidenciaInaccesible
import cl.duoc.aquacheck.data.sync.FotosSincronizadas
import cl.duoc.aquacheck.data.sync.RegistroRemoto
import cl.duoc.aquacheck.data.sync.SolicitudRemota
import cl.duoc.aquacheck.data.sync.bitacoraLocal
import cl.duoc.aquacheck.data.sync.datosRemotos
import cl.duoc.aquacheck.data.sync.epochMillis
import cl.duoc.aquacheck.data.sync.fase
import cl.duoc.aquacheck.data.sync.fasesAprobadas
import cl.duoc.aquacheck.data.sync.local
import cl.duoc.aquacheck.data.sync.remota
import cl.duoc.aquacheck.domain.ReglasBitacora
import cl.duoc.aquacheck.model.Bitacora
import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.model.Rol
import com.google.gson.JsonParseException
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException
import java.io.IOException
import java.util.UUID

class PreChequeoRepository internal constructor(
    private val db: AppDatabase,
    private val api: AquaApi,
    context: Context,
    private val programar: () -> Unit
) {
    private val dao = db.dao()
    private val sync = db.syncDao()
    private val fotos = FotosSincronizadas(context, api)

    val conectividad: Flow<Boolean> = observarConectividad(context)

    fun obtenerTodos(): Flow<List<PreChequeo>> = dao.todos()

    fun porId(id: Int): Flow<PreChequeo?> = dao.porId(id)

    fun lineasBase(centro: String, excluirId: Int = 0): Flow<List<PreChequeo>> =
        dao.lineasBase(centro, excluirId)

    fun sincronizaciones(): Flow<List<Sincronizacion>> = sync.observarTodas()

    fun sincronizacion(id: Int): Flow<Sincronizacion?> = sync.observar(id)

    fun obtenerBitacoras(): Flow<List<Bitacora>> = sync.observarBitacoras()

    fun bitacora(preChequeoId: Int): Flow<Bitacora?> = sync.observarBitacora(preChequeoId.toString())

    suspend fun guardar(preChequeo: PreChequeo): Int {
        require(preChequeo.rolResponsable != Rol.JEFE)
        require(!preChequeo.cerrado || preChequeo.rolResponsable == Rol.SUPERVISOR)
        require(preChequeo.id == 0)
        val id = db.withTransaction {
            val id = dao.insertar(preChequeo).toInt()
            val registro = Sincronizacion(id, UUID.randomUUID().toString())
            val accion = if (preChequeo.cerrado) AccionRemota.APPROVE else AccionRemota.SAVE
            encolar(registro, accion, preChequeo.rolResponsable)
            id
        }
        programar()
        return id
    }

    suspend fun aprobarPreChequeo(preChequeoId: Int, responsable: String): Boolean {
        val encolado = db.withTransaction {
            val registro = sync.buscar(preChequeoId) ?: return@withTransaction false
            val preChequeo = dao.buscar(preChequeoId) ?: return@withTransaction false
            if (registro.estado != EstadoSincronizacion.SINCRONIZADO ||
                registro.fase != FaseFaena.BORRADOR ||
                preChequeo.resultado != Resultado.CUMPLE
            ) return@withTransaction false
            dao.actualizar(preChequeo.copy(supervisor = responsable, cerrado = true))
            encolar(registro, AccionRemota.APPROVE, Rol.SUPERVISOR)
            true
        }
        if (encolado) programar()
        return encolado
    }

    suspend fun iniciarFaena(preChequeoId: Int, responsable: String): Boolean {
        if (responsable.isBlank()) return false
        val encolado = db.withTransaction {
            val registro = sync.buscar(preChequeoId) ?: return@withTransaction false
            if (registro.estado != EstadoSincronizacion.SINCRONIZADO || registro.fase != FaseFaena.APROBADA) {
                return@withTransaction false
            }
            encolar(registro, AccionRemota.START, Rol.SUPERVISOR)
            true
        }
        if (encolado) programar()
        return encolado
    }

    suspend fun guardarBitacora(bitacora: Bitacora) {
        val id = bitacora.preChequeoId.toInt()
        db.withTransaction {
            val registro = checkNotNull(sync.buscar(id))
            val preChequeo = checkNotNull(dao.buscar(id))
            check(registro.fase == FaseFaena.EN_CURSO)
            check(sync.buscarBitacora(bitacora.preChequeoId) == null)
            val registroBitacora = bitacora.copy(faenaId = preChequeo.faenaId, buzo = preChequeo.buzo)
            sync.guardarBitacora(registroBitacora)
            encolar(registro, AccionRemota.CLOSE, Rol.SUPERVISOR)
        }
        programar()
    }

    suspend fun revisarBitacora(preChequeoId: Int, responsable: String) {
        db.withTransaction {
            val registro = checkNotNull(sync.buscar(preChequeoId))
            val bitacora = checkNotNull(sync.buscarBitacora(preChequeoId.toString()))
            check(ReglasBitacora.alertas(bitacora).isNotEmpty())
            if (bitacora.revisadaPor != null) return@withTransaction
            sync.guardarBitacora(
                bitacora.copy(revisadaPor = responsable, revisionEpochMillis = System.currentTimeMillis())
            )
            encolar(registro, AccionRemota.REVIEW, Rol.JEFE)
        }
        programar()
    }

    /** Fecha de la última inmersión registrada del buzo (bitácora), base de la regla de descanso de 24 h. */
    suspend fun ultimaInmersion(buzo: String): Long? = sync.ultimaInmersion(buzo)

    suspend fun reintentarSincronizacion() {
        sync.reintentarErrores()
        programar()
    }

    fun actualizarDesdeServidor() = programar()

    internal suspend fun sincronizar(rol: Rol?): Boolean {
        while (true) {
            val operacion = sync.siguiente() ?: break
            val registro = checkNotNull(sync.buscar(operacion.preChequeoId))
            try {
                enviar(operacion, registro)
            } catch (error: HttpException) {
                val codigo = error.code()
                val conflicto = codigo == 409
                val reintentable = codigo in 500..599 || codigo == 429 || codigo == 408
                registrarError(registro, error.mensajeServidor(), conflicto, reintentable)
                if (reintentable) return false
            } catch (error: EvidenciaInaccesible) {
                registrarError(registro, error.message.orEmpty())
            } catch (_: IOException) {
                registrarError(registro, "El servidor está temporalmente inaccesible.", reintentable = true)
                return false
            } catch (_: JsonParseException) {
                registrarError(registro, "El servidor devolvió una respuesta inválida.")
            }
        }

        if (rol == null) return true
        return try {
            importar(rol)
            true
        } catch (error: HttpException) {
            error.code() !in 500..599 && error.code() != 429 && error.code() != 408
        } catch (_: IOException) {
            false
        } catch (_: JsonParseException) {
            true
        }
    }

    private suspend fun enviar(operacion: OperacionSync, registro: Sincronizacion) {
        val preChequeo = checkNotNull(dao.buscar(operacion.preChequeoId))
        val datos = when (operacion.accion) {
            AccionRemota.SAVE, AccionRemota.APPROVE -> preChequeo.datosRemotos(
                preChequeo.evidencias.map { evidencia -> evidencia.remota(fotos.codificar(evidencia)) }
            )
            AccionRemota.CLOSE -> preChequeo.datosRemotos(
                emptyList(),
                checkNotNull(sync.buscarBitacora(operacion.preChequeoId.toString()))
            )
            AccionRemota.START, AccionRemota.REVIEW -> null
        }
        val confirmacion = api.guardar(
            AquaApiFactory.authorization(Rol.valueOf(operacion.rol)),
            registro.remotoId,
            SolicitudRemota(operacion.operacionId, registro.version, operacion.accion.name, datos)
        )
        if (confirmacion.id != registro.remotoId || confirmacion.operationId != operacion.operacionId ||
            confirmacion.version <= registro.version
        ) throw JsonParseException("Confirmación inconsistente")

        db.withTransaction {
            sync.confirmar(operacion.operacionId)
            val pendientes = sync.pendientes(operacion.preChequeoId)
            sync.guardar(confirmacion.sincronizacion(operacion.preChequeoId, pendientes > 0))
            val fase = confirmacion.fase()
            dao.actualizar(
                preChequeo.copy(
                    resultado = Resultado.valueOf(confirmacion.semaforo),
                    cerrado = fase in fasesAprobadas
                )
            )
            if (pendientes == 0) {
                confirmacion.bitacoraLocal(operacion.preChequeoId)?.let { sync.guardarBitacora(it) }
            }
        }
    }

    private suspend fun importar(rol: Rol) {
        val autorizacion = AquaApiFactory.authorization(rol)
        for (remoto in api.obtenerTodos(autorizacion)) {
            val existente = sync.buscarRemoto(remoto.id)
            if (existente != null &&
                (existente.version >= remoto.version || sync.pendientes(existente.preChequeoId) > 0)
            ) continue

            val local = existente?.preChequeoId?.let { dao.buscar(it) }
            val evidencias = remoto.payload.evidencias.orEmpty().map { evidencia ->
                val anterior = local?.evidencias?.firstOrNull { it.equipo.name == evidencia.equipo }
                val ruta = if (anterior != null && anterior.fechaEpochMillis == evidencia.capturadaEn.epochMillis()) {
                    anterior.ruta
                } else {
                    fotos.descargar(remoto.id, evidencia, autorizacion)
                }
                evidencia.local(ruta, anterior?.rutaReferencia)
            }
            db.withTransaction {
                val actual = sync.buscarRemoto(remoto.id)
                if (actual != null &&
                    (actual.version >= remoto.version || sync.pendientes(actual.preChequeoId) > 0)
                ) return@withTransaction

                val id = if (actual == null) {
                    dao.insertar(remoto.local(0, evidencias)).toInt()
                } else {
                    dao.actualizar(remoto.local(actual.preChequeoId, evidencias))
                    actual.preChequeoId
                }
                sync.guardar(remoto.sincronizacion(id, false))
                remoto.bitacoraLocal(id)?.let { sync.guardarBitacora(it) }
            }
        }
    }

    private suspend fun encolar(registro: Sincronizacion, accion: AccionRemota, rol: Rol) {
        sync.guardar(
            registro.copy(
                estado = if (registro.bloqueada) registro.estado else EstadoSincronizacion.PENDIENTE,
                mensaje = if (registro.bloqueada) registro.mensaje else null
            )
        )
        sync.encolar(
            OperacionSync(
                preChequeoId = registro.preChequeoId,
                operacionId = UUID.randomUUID().toString(),
                accion = accion,
                rol = rol.name
            )
        )
    }

    private suspend fun registrarError(
        registro: Sincronizacion,
        mensaje: String,
        conflicto: Boolean = false,
        reintentable: Boolean = false
    ) {
        sync.guardar(
            registro.copy(
                estado = if (conflicto) EstadoSincronizacion.CONFLICTO else EstadoSincronizacion.ERROR,
                mensaje = mensaje,
                bloqueada = !reintentable
            )
        )
    }

    private fun RegistroRemoto.sincronizacion(idLocal: Int, pendientes: Boolean) = Sincronizacion(
        preChequeoId = idLocal,
        remotoId = id,
        estado = if (pendientes) EstadoSincronizacion.PENDIENTE else EstadoSincronizacion.SINCRONIZADO,
        fase = fase(),
        motivosServidor = motivos.orEmpty(),
        version = version,
        actualizadoEpochMillis = updatedAt.epochMillis()
    )

    private fun HttpException.mensajeServidor(): String {
        val texto = response()?.errorBody()?.use { it.string() }
        val detalle = texto?.let { json ->
            runCatching {
                val objeto = JsonParser.parseString(json).asJsonObject
                (objeto.get("detail") ?: objeto.get("message"))?.asString
            }.getOrNull()
        }
        return detalle ?: "El servidor respondió con el código ${code()}."
    }
}
