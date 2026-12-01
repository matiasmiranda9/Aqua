package cl.duoc.aquacheck.data.sync

import cl.duoc.aquacheck.BuildConfig
import cl.duoc.aquacheck.model.Rol
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import java.util.Locale
import java.util.concurrent.TimeUnit

object AquaApiFactory {
    private val instance by lazy {
        val cliente = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl(BuildConfig.AQUACHECK_API_URL)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    fun retrofit(): Retrofit = instance

    const val PIN_DEMO = "1234"

    fun authorization(rol: Rol): String =
        Credentials.basic(rol.name.lowercase(Locale.ROOT), PIN_DEMO)
}

internal interface AquaApi {
    @PUT("api/v1/records/{id}")
    suspend fun guardar(
        @Header("Authorization") auth: String,
        @Path("id") id: String,
        @Body solicitud: SolicitudRemota
    ): RegistroRemoto

    @GET("api/v1/records")
    suspend fun obtenerTodos(
        @Header("Authorization") auth: String,
        @Query("incluirArchivadas") incluirArchivadas: Boolean = true
    ): List<RegistroRemoto>

    @Streaming
    @GET("api/v1/records/{id}/evidence/{equipo}")
    suspend fun evidencia(
        @Header("Authorization") auth: String,
        @Path("id") id: String,
        @Path("equipo") equipo: String,
        @Query("capturadaEn") capturadaEn: String
    ): ResponseBody
}

internal data class SolicitudRemota(
    val operationId: String,
    val version: Long,
    val action: String,
    val payload: DatosRemotos?,
    val alertaId: String? = null
)

internal data class RegistroRemoto(
    val id: String,
    val version: Long,
    val operationId: String?,
    val semaforo: String,
    val phase: String,
    val updatedAt: String,
    val payload: DatosRemotos,
    val alertas: List<AlertaRemota>? = null,
    val motivos: List<String>? = null,
    val registradoPor: String? = null
)

internal data class DatosRemotos(
    val faenaId: String,
    val centro: String,
    val buzo: String,
    val buzoId: String,
    val supervisor: String,
    val fecha: String,
    val estados: List<String>,
    val observaciones: String,
    val edad: Int?,
    val imc: Double?,
    val examenVigente: Boolean?,
    val puntajeCalbuco: Int?,
    val testEsfuerzoVigente: Boolean?,
    val encuestaRespondida: Boolean,
    val sistolica: Int,
    val diastolica: Int,
    val saturacion: Int,
    val temperatura: Double,
    val frecuenciaCardiaca: Int,
    val glicemia: Int,
    val alertasEncuesta: List<String>,
    val evidencias: List<EvidenciaRemota>,
    val bitacora: BitacoraRemota? = null,
    val rangoProfundidad: String? = null,
    val emergenciaId: String? = null,
    val emergenciaListo: Boolean? = null,
    val puertoCerrado: Boolean? = null,
    val puertoOrigen: String? = null
)

internal data class EvidenciaRemota(
    val equipo: String,
    val capturadaEn: String,
    val responsable: String,
    val estado: String,
    val observaciones: String,
    val imagenBase64: String? = null
)

internal data class AlertaRemota(
    val id: String,
    val tipo: String,
    val motivo: String,
    val fecha: String?,
    val responsable: String?,
    val revisada: Boolean,
    val revisadaPor: String?,
    val revisadaEn: String?
)

internal data class BitacoraRemota(
    val profundidad: Double,
    val tiempoFondo: Int,
    val velocidadDescenso: Double,
    val velocidadAscenso: Double,
    val origen: String,
    val observaciones: String,
    val fecha: String,
    val buzo: String,
    val responsable: String
)
