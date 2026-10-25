package cl.duoc.aquacheck.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prechequeos")
data class PreChequeo(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val centro: String,
    val buzo: String,
    val supervisor: String,
    val fecha: String,
    val estados: List<Estado>,
    val observaciones: String,
    val fotos: List<String>,
    val sistolica: Int,
    val diastolica: Int,
    val saturacion: Int,
    val temperatura: Double,     // NUEVO
    val frecuenciaCardiaca: Int, // NUEVO
    val glicemia: Int,           // NUEVO
    val alertasEncuesta: List<String>,
    val resultado: Resultado
)