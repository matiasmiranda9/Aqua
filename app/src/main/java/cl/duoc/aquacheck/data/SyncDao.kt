package cl.duoc.aquacheck.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import cl.duoc.aquacheck.model.Bitacora
import kotlinx.coroutines.flow.Flow

@Dao
internal interface SyncDao {
    @Query("SELECT * FROM sincronizaciones ORDER BY preChequeoId DESC")
    fun observarTodas(): Flow<List<Sincronizacion>>

    @Query("SELECT * FROM sincronizaciones WHERE preChequeoId = :id")
    fun observar(id: Int): Flow<Sincronizacion?>

    @Query("SELECT * FROM sincronizaciones WHERE preChequeoId = :id")
    suspend fun buscar(id: Int): Sincronizacion?

    @Query("SELECT * FROM sincronizaciones WHERE remotoId = :id")
    suspend fun buscarRemoto(id: String): Sincronizacion?

    @Upsert
    suspend fun guardar(sync: Sincronizacion)

    @Insert
    suspend fun encolar(operacion: OperacionSync)

    @Query("""
        SELECT operaciones_sync.* FROM operaciones_sync
        JOIN sincronizaciones USING (preChequeoId)
        WHERE sincronizaciones.bloqueada = 0
        ORDER BY orden LIMIT 1
    """)
    suspend fun siguiente(): OperacionSync?

    @Query("SELECT COUNT(*) FROM operaciones_sync WHERE preChequeoId = :id")
    suspend fun pendientes(id: Int): Int

    @Query("DELETE FROM operaciones_sync WHERE operacionId = :id")
    suspend fun confirmar(id: String)

    @Query("""
        UPDATE sincronizaciones
        SET estado = 'PENDIENTE', mensaje = NULL, bloqueada = 0
        WHERE estado = 'ERROR'
    """)
    suspend fun reintentarErrores()

    @Query("SELECT MAX(fechaEpochMillis) FROM bitacoras WHERE buzo = :buzo COLLATE NOCASE")
    suspend fun ultimaInmersion(buzo: String): Long?

    @Query("SELECT * FROM bitacoras ORDER BY fechaEpochMillis DESC")
    fun observarBitacoras(): Flow<List<Bitacora>>

    @Query("SELECT * FROM bitacoras WHERE preChequeoId = :id")
    fun observarBitacora(id: String): Flow<Bitacora?>

    @Query("SELECT * FROM bitacoras WHERE preChequeoId = :id")
    suspend fun buscarBitacora(id: String): Bitacora?

    @Upsert
    suspend fun guardarBitacora(bitacora: Bitacora)
}
