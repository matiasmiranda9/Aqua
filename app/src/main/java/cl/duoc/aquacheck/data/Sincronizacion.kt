package cl.duoc.aquacheck.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class EstadoSincronizacion {
    PENDIENTE, SINCRONIZADO, ERROR, CONFLICTO
}

enum class FaseFaena {
    BORRADOR, BLOQUEADA, APROBADA, EN_CURSO, FINALIZADA, ARCHIVADA
}

@Entity(tableName = "sincronizaciones", indices = [Index(value = ["remotoId"], unique = true)])
data class Sincronizacion(
    @PrimaryKey val preChequeoId: Int,
    val remotoId: String,
    val estado: EstadoSincronizacion = EstadoSincronizacion.PENDIENTE,
    val fase: FaseFaena = FaseFaena.BORRADOR,
    val mensaje: String? = null,
    val motivosServidor: List<String> = emptyList(),
    val version: Long = 0,
    val actualizadoEpochMillis: Long = 0,
    val bloqueada: Boolean = false
)

internal enum class AccionRemota {
    SAVE, APPROVE, START, CLOSE, REVIEW
}

@Entity(
    tableName = "operaciones_sync",
    indices = [Index(value = ["operacionId"], unique = true), Index("preChequeoId")]
)
internal data class OperacionSync(
    @PrimaryKey(autoGenerate = true) val orden: Long = 0,
    val preChequeoId: Int,
    val operacionId: String,
    val accion: AccionRemota,
    val rol: String
)
