package cl.duoc.aquacheck.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import cl.duoc.aquacheck.model.PreChequeo
import kotlinx.coroutines.flow.Flow

@Dao
interface PreChequeoDao {
    @Query("SELECT * FROM prechequeos ORDER BY id DESC")
    fun todos(): Flow<List<PreChequeo>>

    @Query("SELECT * FROM prechequeos WHERE id = :id")
    fun porId(id: Int): Flow<PreChequeo?>

    @Query("SELECT * FROM prechequeos WHERE centro = :centro COLLATE NOCASE AND id != :excluirId AND evidencias != '[]' ORDER BY fechaEpochMillis DESC, id DESC")
    fun lineasBase(centro: String, excluirId: Int): Flow<List<PreChequeo>>

    @Query("SELECT * FROM prechequeos WHERE id = :id")
    suspend fun buscar(id: Int): PreChequeo?

    @Insert
    suspend fun insertar(preChequeo: PreChequeo): Long

    @Update
    suspend fun actualizar(preChequeo: PreChequeo)
}
