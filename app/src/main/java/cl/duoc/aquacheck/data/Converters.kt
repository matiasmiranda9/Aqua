package cl.duoc.aquacheck.data

import androidx.room.TypeConverter
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.EvidenciaEquipo
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {
    private val gson = Gson()
    private val stringsType = object : TypeToken<List<String>>() {}.type
    private val evidenceType = object : TypeToken<List<EvidenciaEquipo>>() {}.type

    @TypeConverter
    fun estadosATexto(lista: List<Estado>) = lista.joinToString(",") { it.name }

    @TypeConverter
    fun textoAEstados(texto: String): List<Estado> =
        if (texto.isEmpty()) emptyList() else texto.split(",").map(Estado::valueOf)

    @TypeConverter
    fun listaATexto(lista: List<String>): String = gson.toJson(lista)

    @TypeConverter
    fun textoALista(texto: String): List<String> = when {
        texto.isEmpty() -> emptyList()
        texto.startsWith("[") -> runCatching { gson.fromJson<List<String>>(texto, stringsType) }
            .getOrElse { texto.split("|") }
        else -> texto.split("|")
    }

    @TypeConverter
    fun evidenciasATexto(lista: List<EvidenciaEquipo>): String = gson.toJson(lista)

    @TypeConverter
    fun textoAEvidencias(texto: String): List<EvidenciaEquipo> = gson.fromJson(texto, evidenceType)
}
