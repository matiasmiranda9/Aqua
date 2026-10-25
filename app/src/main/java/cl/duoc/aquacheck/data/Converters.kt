package cl.duoc.aquacheck.data

import androidx.room.TypeConverter
import cl.duoc.aquacheck.model.Estado

// Room solo guarda tipos simples. Estos conversores transforman las listas a texto y de vuelta.
class Converters {
    @TypeConverter
    fun estadosATexto(lista: List<Estado>) = lista.joinToString(",") { it.name }

    @TypeConverter
    fun textoAEstados(texto: String) =
        if (texto.isEmpty()) emptyList() else texto.split(",").map { Estado.valueOf(it) }

    @TypeConverter
    fun listaATexto(lista: List<String>) = lista.joinToString("|")

    @TypeConverter
    fun textoALista(texto: String) = if (texto.isEmpty()) emptyList() else texto.split("|")
}