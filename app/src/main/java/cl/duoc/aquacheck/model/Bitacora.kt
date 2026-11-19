package cl.duoc.aquacheck.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bitacoras")
data class Bitacora(
    @PrimaryKey val preChequeoId: String,
    val faenaId: String,
    val buzo: String,
    val fechaEpochMillis: Long,
    val profundidad: Double,
    val tiempoFondo: Int,
    val descenso: Double,
    val ascenso: Double,
    val origen: String,
    val observaciones: String,
    val responsable: String,
    val revisadaPor: String? = null,
    val revisionEpochMillis: Long? = null
)
