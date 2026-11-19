package cl.duoc.aquacheck.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cl.duoc.aquacheck.data.sync.AquaApi
import cl.duoc.aquacheck.data.sync.AquaApiFactory
import cl.duoc.aquacheck.data.sync.RegistroRemoto
import cl.duoc.aquacheck.data.sync.SolicitudRemota
import cl.duoc.aquacheck.model.Bitacora
import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.EquipoEvidencia
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.EvidenciaEquipo
import cl.duoc.aquacheck.model.PreChequeo
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.viewmodel.NuevoViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.io.IOException
import java.time.Instant
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class PersistenciaSincronizacionTest {
    private val contexto: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun mantieneColaIdentidadYConflictosAlReabrirRoom() = runBlocking {
        val nombre = "ea4-offline-${UUID.randomUUID()}.db"
        val api = ApiDePrueba()
        try {
            val id = abrir(nombre).conCierre { db ->
                val repo = PreChequeoRepository(db, api, contexto) {}
                repo.guardar(ficha())
            }
            abrir(nombre).conCierre { db ->
                val repo = PreChequeoRepository(db, api, contexto) {}
                assertEquals(EstadoSincronizacion.PENDIENTE, repo.sincronizacion(id).first()?.estado)
                assertEquals("Alicia Rojas", repo.porId(id).first()?.buzo)
                assertFalse(repo.sincronizar(null))
                assertEquals(EstadoSincronizacion.ERROR, repo.sincronizacion(id).first()?.estado)
                api.sinConexion = false
                assertTrue(repo.sincronizar(null))
                assertEquals(EstadoSincronizacion.SINCRONIZADO, repo.sincronizacion(id).first()?.estado)
                assertEquals(FaseFaena.BLOQUEADA, repo.sincronizacion(id).first()?.fase)
                assertEquals(1, api.operaciones.distinct().size)
                assertEquals(0, db.syncDao().pendientes(id))
                assertFalse(repo.aprobarPreChequeo(id, "Supervisor simulado"))

                val conflicto = repo.guardar(ficha())
                api.conflicto = true
                assertTrue(repo.sincronizar(null))
                repo.reintentarSincronizacion()
                assertEquals(EstadoSincronizacion.CONFLICTO, repo.sincronizacion(conflicto).first()?.estado)
                assertEquals(1, db.syncDao().pendientes(conflicto))
                assertNotNull(repo.porId(conflicto).first())

                api.conflicto = false
                api.acuseInvalido = true
                val invalido = repo.guardar(ficha())
                assertTrue(repo.sincronizar(null))
                assertEquals(EstadoSincronizacion.ERROR, repo.sincronizacion(invalido).first()?.estado)
                assertEquals(1, db.syncDao().pendientes(invalido))
                api.acuseInvalido = false
                repo.reintentarSincronizacion()
                assertTrue(repo.sincronizar(null))
                assertEquals(EstadoSincronizacion.SINCRONIZADO, repo.sincronizacion(invalido).first()?.estado)

                val fotoPerdida = repo.guardar(ficha().copy(evidencias = listOf(
                    EvidenciaEquipo(EquipoEvidencia.AIRE, "file:///foto-inexistente.jpg", 1, "Supervisor", Estado.CUMPLE)
                )))
                assertTrue(repo.sincronizar(null))
                assertEquals(EstadoSincronizacion.ERROR, repo.sincronizacion(fotoPerdida).first()?.estado)
            }
        } finally {
            contexto.deleteDatabase(nombre)
        }
    }

    @Test
    fun migraHistoricoDeLaVersionAnteriorSinDarAprobacion() = runBlocking {
        val nombre = "ea4-migracion-${UUID.randomUUID()}.db"
        val archivo = contexto.getDatabasePath(nombre)
        try {
            archivo.parentFile?.mkdirs()
            SQLiteDatabase.openOrCreateDatabase(archivo, null).use { sql ->
                sql.execSQL("""
                    CREATE TABLE prechequeos (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, centro TEXT NOT NULL,
                        buzo TEXT NOT NULL, supervisor TEXT NOT NULL, fecha TEXT NOT NULL,
                        estados TEXT NOT NULL, observaciones TEXT NOT NULL, fotos TEXT NOT NULL,
                        sistolica INTEGER NOT NULL, diastolica INTEGER NOT NULL, saturacion INTEGER NOT NULL,
                        temperatura REAL NOT NULL, frecuenciaCardiaca INTEGER NOT NULL, glicemia INTEGER NOT NULL,
                        alertasEncuesta TEXT NOT NULL, resultado TEXT NOT NULL
                    )
                """.trimIndent())
                sql.execSQL("""
                    INSERT INTO prechequeos VALUES (1, 'Centro anterior', 'Ficha anterior', 'Supervisor',
                    '25-10-2026 21:00', 'CUMPLE', 'Histórico', '', 120, 80, 98, 36.5, 75, 95, '', 'CUMPLE')
                """.trimIndent())
                sql.version = 2
            }
            abrir(nombre).conCierre { db ->
                val repo = PreChequeoRepository(db, ApiDePrueba(), contexto) {}
                val registro = repo.porId(1).first()
                assertEquals("Histórico", registro?.observaciones)
                assertEquals(false, registro?.cerrado)
                assertEquals(null, repo.sincronizacion(1).first())
            }
        } finally {
            contexto.deleteDatabase(nombre)
        }
    }

    @Test
    fun conservaLaFotoAdjuntaDespuesDeEliminarLaImagenOriginal() = runBlocking {
        val (origen, uri) = crearFotoEvidencia(contexto, ".png")
        val muestra = guardarFotoTemporal()
        try {
            muestra.copyTo(origen, overwrite = true)
            Room.inMemoryDatabaseBuilder(contexto, AppDatabase::class.java).build().conCierre { db ->
                val vm = NuevoViewModel(PreChequeoRepository(db, ApiDePrueba(), contexto) {}, SavedStateHandle())
                vm.procesarFoto(contexto, EquipoEvidencia.FILTROS, uri, eliminarOrigen = true)
                val estado = withTimeout(10_000) { vm.ui.first { !it.procesandoFoto } }
                val foto = checkNotNull(estado.fotosEquipos[EquipoEvidencia.FILTROS])
                assertFalse(origen.exists())
                assertTrue(contexto.contentResolver.openInputStream(Uri.parse(foto.ruta))?.use { it.read() >= 0 } == true)
                vm.borrarFoto(contexto, EquipoEvidencia.FILTROS)
                assertTrue(vm.ui.value.fotosEquipos.isEmpty())
            }
        } finally {
            muestra.delete()
            origen.delete()
        }
    }

    @Test
    fun sincronizaCuatroFotosUnaFaenaYLasAlertasEntreDosBasesRoom() = runBlocking {
        val url = InstrumentationRegistry.getArguments().getString("aquacheckBackend").orEmpty()
        assumeTrue("Se requiere aquacheckBackend apuntando a un servidor de pruebas", url.isNotBlank())
        val api = Retrofit.Builder().baseUrl(url)
            .addConverterFactory(GsonConverterFactory.create())
            .build().create(AquaApi::class.java)
        if (url == cl.duoc.aquacheck.BuildConfig.AQUACHECK_API_URL) {
            val catalogo = CatalogoRepository(contexto)
            catalogo.actualizar(Rol.JEFE)
            assertTrue(catalogo.catalogo.first().faenas.any { it.id == "fc-101" })
        }
        val foto = guardarFotoTemporal()
        try {
            val ahora = System.currentTimeMillis()
            val evidencias = EquipoEvidencia.entries.map {
                EvidenciaEquipo(it, Uri.fromFile(foto).toString(), ahora, "Buzo simulado", Estado.CUMPLE)
            }
            Room.inMemoryDatabaseBuilder(contexto, AppDatabase::class.java).build().conCierre { primera ->
                val repo = PreChequeoRepository(primera, api, contexto) {}
                val id = repo.guardar(ficha().copy(
                    resultado = Resultado.CUMPLE, rolResponsable = Rol.BUZO, evidencias = evidencias
                ))
                val pendiente = checkNotNull(repo.sincronizacion(id).first())
                assertEquals(EstadoSincronizacion.PENDIENTE, pendiente.estado)
                assertEquals(FaseFaena.BORRADOR, pendiente.fase)
                assertTrue(repo.sincronizar(Rol.BUZO))
                assertTrue(repo.aprobarPreChequeo(id, "Supervisor simulado"))
                assertTrue(repo.sincronizar(Rol.SUPERVISOR))
                assertEquals(FaseFaena.APROBADA, repo.sincronizacion(id).first()?.fase)
                assertTrue(repo.iniciarFaena(id, "Supervisor simulado"))
                assertTrue(repo.sincronizar(Rol.SUPERVISOR))
                assertEquals(FaseFaena.EN_CURSO, repo.sincronizacion(id).first()?.fase)

                repo.guardarBitacora(Bitacora(
                    id.toString(), "fc-101", "Alicia Rojas", ahora, 18.0, 22, 25.0, 10.0,
                    "CENSUS", "Simulación", "Supervisor simulado"
                ))
                assertEquals(EstadoSincronizacion.PENDIENTE, repo.sincronizacion(id).first()?.estado)
                assertTrue(repo.sincronizar(Rol.SUPERVISOR))
                assertEquals(FaseFaena.FINALIZADA, repo.sincronizacion(id).first()?.fase)
                assertTrue(repo.lineasBase("Centro Calbuco").first().any { it.id == id })

                Room.inMemoryDatabaseBuilder(contexto, AppDatabase::class.java).build().conCierre { segunda ->
                    val jefe = PreChequeoRepository(segunda, api, contexto) {}
                    assertTrue(jefe.sincronizar(Rol.JEFE))
                    val importado = jefe.sincronizaciones().first().first { it.remotoId == pendiente.remotoId }
                    val registro = checkNotNull(jefe.porId(importado.preChequeoId).first())
                    assertEquals(Rol.BUZO, registro.rolResponsable)
                    assertEquals(4, registro.evidencias.size)
                    registro.evidencias.forEach { evidencia ->
                        val uri = Uri.parse(evidencia.ruta)
                        assertTrue(contexto.contentResolver.openInputStream(uri)?.use { it.read() >= 0 } == true)
                    }
                    jefe.revisarBitacora(importado.preChequeoId, "Jefe simulado")
                    assertTrue(jefe.sincronizar(Rol.JEFE))
                    assertNotNull(jefe.bitacora(importado.preChequeoId).first()?.revisadaPor)
                    jefe.revisarBitacora(importado.preChequeoId, "Jefe simulado")
                }
                assertTrue(repo.sincronizar(Rol.SUPERVISOR))
                assertNotNull(repo.bitacora(id).first()?.revisadaPor)
                assertEquals(5L, repo.sincronizacion(id).first()?.version)
            }
        } finally {
            foto.delete()
        }
    }

    private fun guardarFotoTemporal(): File {
        val foto = File.createTempFile("ea4-smoke", ".png", contexto.cacheDir)
        val imagen = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        try {
            foto.outputStream().use { imagen.compress(Bitmap.CompressFormat.PNG, 100, it) }
        } finally {
            imagen.recycle()
        }
        return foto
    }

    private inline fun <T> AppDatabase.conCierre(bloque: (AppDatabase) -> T): T =
        try {
            bloque(this)
        } finally {
            close()
        }

    private fun abrir(nombre: String) = Room.databaseBuilder(contexto, AppDatabase::class.java, nombre)
        .addMigrations(migracion1a3, migracion2a3).build()

    private fun ficha() = PreChequeo(
        centro = "Centro Calbuco", buzo = "Alicia Rojas", supervisor = "Ficha simulada",
        fecha = "19-11-2026 09:00", estados = List(CHECKLIST.size) { Estado.CUMPLE },
        observaciones = "", fotos = emptyList(), sistolica = 120, diastolica = 80, saturacion = 98,
        temperatura = 36.5, frecuenciaCardiaca = 75, glicemia = 95, alertasEncuesta = emptyList(),
        resultado = Resultado.REQUIERE_REVISION, faenaId = "fc-101", buzoId = "bz-01", edad = 34,
        imc = 24.0, examenVigente = true, puntajeCalbuco = 85, encuestaRespondida = true,
        fechaEpochMillis = System.currentTimeMillis(), motivos = listOf("Faltan fotos obligatorias")
    )

    private class ApiDePrueba : AquaApi {
        var sinConexion = true
        var conflicto = false
        var acuseInvalido = false
        val operaciones = mutableListOf<String>()

        override suspend fun guardar(auth: String, id: String, solicitud: SolicitudRemota): RegistroRemoto {
            assertEquals(AquaApiFactory.authorization(Rol.SUPERVISOR), auth)
            operaciones += solicitud.operationId
            if (sinConexion) throw IOException("Sin red de prueba")
            if (conflicto) throw HttpException(Response.error<RegistroRemoto>(
                409, """{"detail":"Versión en conflicto"}""".toResponseBody("application/json".toMediaType())
            ))
            return RegistroRemoto(
                id, 1, if (acuseInvalido) "acuse-desconocido" else solicitud.operationId,
                Resultado.REQUIERE_REVISION.name, FaseFaena.BLOQUEADA.name,
                Instant.now().toString(), checkNotNull(solicitud.payload)
            )
        }

        override suspend fun obtenerTodos(auth: String, incluirArchivadas: Boolean): List<RegistroRemoto> = emptyList()

        override suspend fun evidencia(auth: String, id: String, equipo: String, capturadaEn: String): ResponseBody =
            error("La prueba local no descarga fotos.")
    }
}
