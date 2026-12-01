package cl.duoc.aquacheck.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cl.duoc.aquacheck.data.sync.AquaApiFactory
import cl.duoc.aquacheck.model.CatalogoFaenas
import cl.duoc.aquacheck.model.CatalogoSimulado
import cl.duoc.aquacheck.model.CentroCultivo
import cl.duoc.aquacheck.model.FaenaCatalogo
import cl.duoc.aquacheck.model.FichaBuzo
import cl.duoc.aquacheck.model.Rol
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.http.GET
import retrofit2.http.Header
import java.io.IOException

private val Context.catalogoCache by preferencesDataStore("catalogo_faenas")
private val claveCatalogo = stringPreferencesKey("catalogo")

internal data class EntradaCatalogo(val id: String, val nombre: String, val centroId: String?, val edad: Int?)

internal interface CatalogoApi {
    @GET("api/v1/sites")
    suspend fun centros(@Header("Authorization") autorizacion: String): List<EntradaCatalogo>

    @GET("api/v1/operations")
    suspend fun faenas(@Header("Authorization") autorizacion: String): List<EntradaCatalogo>

    @GET("api/v1/divers")
    suspend fun buzos(@Header("Authorization") autorizacion: String): List<EntradaCatalogo>
}

class CatalogoRepository(context: Context) {
    private val cache = context.applicationContext.catalogoCache
    private val api by lazy { AquaApiFactory.retrofit().create(CatalogoApi::class.java) }

    val catalogo = cache.data
        .map { preferencias -> preferencias[claveCatalogo]?.let(::decodificar) ?: CatalogoSimulado }
        .catch { error ->
            if (error is IOException) emit(CatalogoSimulado) else throw error
        }

    suspend fun actualizar(rol: Rol) = coroutineScope {
        val autorizacion = AquaApiFactory.authorization(rol)
        val centros = async { api.centros(autorizacion) }
        val faenas = async { api.faenas(autorizacion) }
        val buzos = async { api.buzos(autorizacion) }
        val catalogoRemoto = listOf(centros.await(), faenas.await(), buzos.await())
        val json = JSONArray()
        catalogoRemoto.forEach { entradas ->
            val lista = JSONArray()
            entradas.forEach { entrada ->
                lista.put(JSONObject().put("id", entrada.id).put("nombre", entrada.nombre)
                    .put("centroId", entrada.centroId).put("edad", entrada.edad))
            }
            json.put(lista)
        }
        cache.edit { it[claveCatalogo] = json.toString() }
        Unit
    }

    private fun decodificar(texto: String): CatalogoFaenas? = runCatching {
        val json = JSONArray(texto)
        val centros = json.getJSONArray(0).elementos { CentroCultivo(getString("id"), getString("nombre")) }
        val ids = centros.map { it.id }.toSet()
        val faenas = json.getJSONArray(1).elementos {
            FaenaCatalogo(getString("id"), getString("centroId"), getString("nombre"))
        }.filter { it.centroId in ids }
        val buzos = json.getJSONArray(2).elementos {
            val id = getString("id")
            val extras = CatalogoSimulado.buzos.firstOrNull { it.id == id }
            FichaBuzo(
                id, getString("nombre"), getInt("edad"),
                puntajeEscuela = extras?.puntajeEscuela,
                habilitado = extras?.habilitado ?: false,
                centrosIds = extras?.centrosIds.orEmpty(),
                documentos = extras?.documentos.orEmpty()
            )
        }
        CatalogoFaenas(centros, faenas, buzos)
    }.getOrNull()

    private fun <T> JSONArray.elementos(transformar: JSONObject.() -> T): List<T> =
        List(length()) { getJSONObject(it).transformar() }
}
