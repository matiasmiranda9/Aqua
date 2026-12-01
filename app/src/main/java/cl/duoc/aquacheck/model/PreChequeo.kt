package cl.duoc.aquacheck.model

import androidx.room.ColumnInfo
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
    val temperatura: Double,
    val frecuenciaCardiaca: Int,
    val glicemia: Int,
    val alertasEncuesta: List<String>,
    val resultado: Resultado,
    @ColumnInfo(defaultValue = "''") val faenaId: String = "",
    @ColumnInfo(defaultValue = "''") val buzoId: String = "",
    val edad: Int? = null,
    val imc: Double? = null,
    val examenVigente: Boolean? = null,
    val puntajeCalbuco: Int? = null,
    val testEsfuerzoVigente: Boolean? = null,
    @ColumnInfo(defaultValue = "0") val encuestaRespondida: Boolean = false,
    @ColumnInfo(defaultValue = "0") val fechaEpochMillis: Long = 0,
    @ColumnInfo(defaultValue = "''") val motivos: List<String> = emptyList(),
    @ColumnInfo(defaultValue = "'[]'") val evidencias: List<EvidenciaEquipo> = emptyList(),
    @ColumnInfo(defaultValue = "0") val cerrado: Boolean = false,
    @ColumnInfo(defaultValue = "'SUPERVISOR'") val rolResponsable: Rol = Rol.SUPERVISOR,
    @ColumnInfo(defaultValue = "''") val rangoProfundidad: String = "",
    @ColumnInfo(defaultValue = "''") val emergenciaId: String = "",
    @ColumnInfo(defaultValue = "''") val emergencia: String = "",
    @ColumnInfo(defaultValue = "0") val emergenciaListo: Boolean = false,
    @ColumnInfo(defaultValue = "0") val puertoCerrado: Boolean = false,
    @ColumnInfo(defaultValue = "''") val puertoOrigen: String = ""
)
