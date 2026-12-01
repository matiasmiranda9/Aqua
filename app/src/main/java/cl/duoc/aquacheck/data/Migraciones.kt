package cl.duoc.aquacheck.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val migracion2a3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.agregarCamposEA4()
        db.crearTablasEA4()
    }
}

internal val migracion1a3 = object : Migration(1, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE prechequeos (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, centro TEXT NOT NULL,
                buzo TEXT NOT NULL, supervisor TEXT NOT NULL, fecha TEXT NOT NULL,
                estados TEXT NOT NULL, observaciones TEXT NOT NULL, fotos TEXT NOT NULL,
                sistolica INTEGER NOT NULL, diastolica INTEGER NOT NULL, saturacion INTEGER NOT NULL,
                temperatura REAL NOT NULL, frecuenciaCardiaca INTEGER NOT NULL, glicemia INTEGER NOT NULL,
                alertasEncuesta TEXT NOT NULL, resultado TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            INSERT INTO prechequeos (
                id, centro, buzo, supervisor, fecha, estados, observaciones, fotos, sistolica,
                diastolica, saturacion, temperatura, frecuenciaCardiaca, glicemia, alertasEncuesta, resultado
            )
            SELECT p.id, p.centro, p.buzo, p.supervisor, trim(p.fecha || ' ' || p.hora),
                coalesce((SELECT group_concat(i.estado, ',') FROM items_chequeo i WHERE i.preChequeoId = p.id), ''),
                trim(coalesce((SELECT group_concat(i.nombre || ': ' || i.observacion, char(10))
                    FROM items_chequeo i WHERE i.preChequeoId = p.id AND i.observacion != ''), '')
                    || CASE WHEN p.postCompletado = 1 THEN char(10) || 'Post-chequeo anterior: '
                        || p.postCondicion || ' ' || p.postObservacion ELSE '' END),
                coalesce((SELECT group_concat(i.fotoUri, '|') FROM items_chequeo i
                    WHERE i.preChequeoId = p.id AND i.fotoUri != ''), ''),
                coalesce(p.sistolica, 0), coalesce(p.diastolica, 0), coalesce(p.saturacion, 0),
                0.0, coalesce(p.pulso, 0), 0,
                trim(CASE WHEN p.sintomas = 1 THEN 'Síntomas|' ELSE '' END
                    || CASE WHEN p.malDescanso = 1 THEN 'Mal descanso|' ELSE '' END
                    || CASE WHEN p.medicamentos = 1 THEN 'Medicamentos|' ELSE '' END, '|'),
                coalesce(p.resultado, 'REQUIERE_REVISION')
            FROM pre_chequeos p
        """.trimIndent())
        db.agregarCamposEA4()
        db.crearTablasEA4()
    }
}

private fun SupportSQLiteDatabase.agregarCamposEA4() {
    val columnas = linkedMapOf(
        "faenaId" to "TEXT NOT NULL DEFAULT ''",
        "buzoId" to "TEXT NOT NULL DEFAULT ''",
        "edad" to "INTEGER",
        "imc" to "REAL",
        "examenVigente" to "INTEGER",
        "puntajeCalbuco" to "INTEGER",
        "testEsfuerzoVigente" to "INTEGER",
        "encuestaRespondida" to "INTEGER NOT NULL DEFAULT 0",
        "fechaEpochMillis" to "INTEGER NOT NULL DEFAULT 0",
        "motivos" to "TEXT NOT NULL DEFAULT ''",
        "evidencias" to "TEXT NOT NULL DEFAULT '[]'",
        "cerrado" to "INTEGER NOT NULL DEFAULT 0",
        "rolResponsable" to "TEXT NOT NULL DEFAULT 'SUPERVISOR'"
    )
    columnas.forEach { (nombre, tipo) ->
        execSQL("ALTER TABLE prechequeos ADD COLUMN `$nombre` $tipo")
    }
}

private fun SupportSQLiteDatabase.crearTablasEA4() {
    execSQL("""
        CREATE TABLE bitacoras (
            preChequeoId TEXT PRIMARY KEY NOT NULL, faenaId TEXT NOT NULL, buzo TEXT NOT NULL,
            fechaEpochMillis INTEGER NOT NULL, profundidad REAL NOT NULL, tiempoFondo INTEGER NOT NULL,
            descenso REAL NOT NULL, ascenso REAL NOT NULL, origen TEXT NOT NULL, observaciones TEXT NOT NULL,
            responsable TEXT NOT NULL, revisadaPor TEXT, revisionEpochMillis INTEGER
        )
    """.trimIndent())
    execSQL("""
        CREATE TABLE sincronizaciones (
            preChequeoId INTEGER PRIMARY KEY NOT NULL, remotoId TEXT NOT NULL, estado TEXT NOT NULL,
            fase TEXT NOT NULL, mensaje TEXT, motivosServidor TEXT NOT NULL, version INTEGER NOT NULL,
            actualizadoEpochMillis INTEGER NOT NULL, bloqueada INTEGER NOT NULL
        )
    """.trimIndent())
    execSQL("CREATE UNIQUE INDEX index_sincronizaciones_remotoId ON sincronizaciones (remotoId)")
    execSQL("""
        CREATE TABLE operaciones_sync (
            orden INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, preChequeoId INTEGER NOT NULL,
            operacionId TEXT NOT NULL, accion TEXT NOT NULL, rol TEXT NOT NULL
        )
    """.trimIndent())
    execSQL("CREATE UNIQUE INDEX index_operaciones_sync_operacionId ON operaciones_sync (operacionId)")
    execSQL("CREATE INDEX index_operaciones_sync_preChequeoId ON operaciones_sync (preChequeoId)")
}

internal val migracion3a4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val columnas = linkedMapOf(
            "rangoProfundidad" to "TEXT NOT NULL DEFAULT ''",
            "emergenciaId" to "TEXT NOT NULL DEFAULT ''",
            "emergencia" to "TEXT NOT NULL DEFAULT ''",
            "emergenciaListo" to "INTEGER NOT NULL DEFAULT 0",
            "puertoCerrado" to "INTEGER NOT NULL DEFAULT 0",
            "puertoOrigen" to "TEXT NOT NULL DEFAULT ''"
        )
        columnas.forEach { (nombre, tipo) ->
            db.execSQL("ALTER TABLE prechequeos ADD COLUMN `$nombre` $tipo")
        }
    }
}
