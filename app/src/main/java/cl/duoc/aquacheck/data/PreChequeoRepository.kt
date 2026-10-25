package cl.duoc.aquacheck.data

import cl.duoc.aquacheck.model.PreChequeo
import kotlinx.coroutines.flow.Flow

class PreChequeoRepository(private val dao: PreChequeoDao) {
    fun obtenerTodos(): Flow<List<PreChequeo>> = dao.todos()

    fun porId(id: Int): Flow<PreChequeo?> = dao.porId(id)

    suspend fun guardar(preChequeo: PreChequeo) {
        dao.insertar(preChequeo)
    }
}