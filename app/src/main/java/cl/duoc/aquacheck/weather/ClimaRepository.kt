package cl.duoc.aquacheck.weather

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.IOException
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

private val Context.cacheClima by preferencesDataStore(name = "clima_calbuco")

internal data class ClimaCalbuco(
    val horaLocal: LocalDateTime,
    val temperatura: Double,
    val viento: Double,
    val rafagas: Double,
    val codigo: Int
) {
    val condicion: String
        get() = when (codigo) {
            0 -> "Despejado"
            1, 2 -> "Parcialmente nublado"
            3 -> "Cubierto"
            45, 48 -> "Niebla"
            51, 53, 55, 56, 57 -> "Llovizna"
            61, 63, 65, 66, 67, 80, 81, 82 -> "Lluvia"
            71, 73, 75, 77, 85, 86 -> "Nieve"
            95, 96, 99 -> "Tormenta"
            else -> "Condición sin clasificar"
        }
}

internal interface ClimaApi {
    @GET("v1/forecast")
    suspend fun condiciones(
        @Query("latitude") latitud: Double = -41.77,
        @Query("longitude") longitud: Double = -73.13,
        @Query("current") campos: String = "temperature_2m,wind_speed_10m,wind_gusts_10m,weather_code",
        @Query("timezone") zona: String = "America/Santiago"
    ): RespuestaClima
}

internal data class RespuestaClima(@SerializedName("current") val current: CondicionesClima? = null)

internal data class CondicionesClima(
    @SerializedName("time") val time: String? = null,
    @SerializedName("temperature_2m") val temperatura: Double? = null,
    @SerializedName("wind_speed_10m") val viento: Double? = null,
    @SerializedName("wind_gusts_10m") val rafagas: Double? = null,
    @SerializedName("weather_code") val codigo: Int? = null
) {
    fun aClima(): ClimaCalbuco {
        val hora = time?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
        val temp = temperatura?.takeIf { it.isFinite() }
        val vientoValido = viento?.takeIf { it.isFinite() && it >= 0 }
        val rafagasValidas = rafagas?.takeIf { it.isFinite() && it >= 0 }
        val codigoValido = codigo?.takeIf { it in 0..99 }
        return if (hora != null && temp != null && vientoValido != null && rafagasValidas != null && codigoValido != null) {
            ClimaCalbuco(hora, temp, vientoValido, rafagasValidas, codigoValido)
        } else {
            throw IOException("La respuesta meteorológica está incompleta")
        }
    }
}

internal class ClimaRepository(
    private val api: ClimaApi,
    private val preferencias: DataStore<Preferences>
) {
    val clima: Flow<ClimaCalbuco?> = preferencias.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }.map { datos ->
        runCatching {
            CondicionesClima(
                time = datos[HORA],
                temperatura = datos[TEMPERATURA],
                viento = datos[VIENTO],
                rafagas = datos[RAFAGAS],
                codigo = datos[CODIGO]
            ).aClima()
        }.getOrNull()
    }

    suspend fun actualizar() {
        val clima = api.condiciones().current?.aClima()
            ?: throw IOException("El servicio meteorológico no devolvió condiciones actuales")
        preferencias.edit { datos ->
            datos[HORA] = clima.horaLocal.toString()
            datos[TEMPERATURA] = clima.temperatura
            datos[VIENTO] = clima.viento
            datos[RAFAGAS] = clima.rafagas
            datos[CODIGO] = clima.codigo
        }
    }

    companion object {
        private val HORA = stringPreferencesKey("hora")
        private val TEMPERATURA = doublePreferencesKey("temperatura")
        private val VIENTO = doublePreferencesKey("viento")
        private val RAFAGAS = doublePreferencesKey("rafagas")
        private val CODIGO = intPreferencesKey("codigo")

        fun crear(context: Context): ClimaRepository {
            val cliente = OkHttpClient.Builder().callTimeout(12, TimeUnit.SECONDS).build()
            val api = Retrofit.Builder()
                .baseUrl("https://api.open-meteo.com/")
                .client(cliente)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ClimaApi::class.java)
            return ClimaRepository(api, context.applicationContext.cacheClima)
        }
    }
}
