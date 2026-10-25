package cl.duoc.aquacheck.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import cl.duoc.aquacheck.model.PreChequeo
import kotlinx.coroutines.flow.Flow

// Las consultas SQL a la tabla. Room genera la implementación.
// Los métodos que devuelven Flow avisan solos cuando la tabla cambia.
@Dao
interface PreChequeoDao {
    @Query("SELECT * FROM prechequeos ORDER BY id DESC")
    fun todos(): Flow<List<PreChequeo>>

    @Query("SELECT * FROM prechequeos WHERE id = :id")
    fun porId(id: Int): Flow<PreChequeo?>

    // `suspend`: se ejecuta en segundo plano, no congela la pantalla
    @Insert
    suspend fun insertar(p: PreChequeo)
}