package cl.duoc.aquacheck.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.aquacheck.AquaCheckApp
import cl.duoc.aquacheck.data.CatalogoRepository
import cl.duoc.aquacheck.data.EstadoSincronizacion
import cl.duoc.aquacheck.data.FaseFaena
import cl.duoc.aquacheck.data.Sincronizacion
import cl.duoc.aquacheck.domain.Elegibilidad
import cl.duoc.aquacheck.domain.PuertoCapitania
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.model.visiblePara
import cl.duoc.aquacheck.ui.screens.AlertasScreen
import cl.duoc.aquacheck.ui.screens.BitacoraScreen
import cl.duoc.aquacheck.ui.screens.CatalogoScreen
import cl.duoc.aquacheck.ui.screens.DashboardScreen
import cl.duoc.aquacheck.ui.screens.DetalleScreen
import cl.duoc.aquacheck.ui.screens.HistorialScreen
import cl.duoc.aquacheck.ui.screens.LoginScreen
import cl.duoc.aquacheck.ui.screens.NuevoScreen
import cl.duoc.aquacheck.viewmodel.CatalogoViewModel
import cl.duoc.aquacheck.viewmodel.Fabrica
import cl.duoc.aquacheck.viewmodel.FaenasViewModel
import cl.duoc.aquacheck.viewmodel.NuevoViewModel
import cl.duoc.aquacheck.viewmodel.SesionViewModel
import cl.duoc.aquacheck.weather.ClimaViewModel

private const val rutaNuevo = "nuevo/{faenaId}/{centro}/{buzoId}/{buzo}/{edad}"
private val argumentosNuevo = listOf(
    navArgument("faenaId") { type = NavType.StringType },
    navArgument("centro") { type = NavType.StringType },
    navArgument("buzoId") { type = NavType.StringType },
    navArgument("buzo") { type = NavType.StringType },
    navArgument("edad") { type = NavType.IntType }
)
private val argumentoRegistro = listOf(navArgument("id") { type = NavType.IntType })

@Composable
fun AppNavigation(sesion: SesionViewModel) {
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val usuario by sesion.usuario.collectAsState()
    val restaurando by sesion.restaurando.collectAsState()
    val app = LocalContext.current.applicationContext as AquaCheckApp
    val fabrica = remember(app) {
        viewModelFactory {
            initializer { FaenasViewModel(app.repositorio) }
            initializer { CatalogoViewModel(CatalogoRepository(app)) }
        }
    }
    val faenas: FaenasViewModel = viewModel(factory = fabrica)
    val climaVm: ClimaViewModel = viewModel(factory = ClimaViewModel.fabrica(app))
    val clima by climaVm.estado.collectAsState()
    val catalogoVm: CatalogoViewModel = viewModel(factory = fabrica)
    val sincronizaciones by faenas.sincronizaciones.collectAsState()
    val conectividad by faenas.conectividad.collectAsState()
    val registros by faenas.registros.collectAsState()
    val rol = usuario?.rol
    val visibles = remember(registros, rol) {
        if (rol == null) emptyList() else registros.filter { it.visiblePara(rol) }
    }
    val idsVisibles = remember(visibles) { visibles.map { it.id }.toSet() }
    val estados = remember(sincronizaciones, idsVisibles) {
        sincronizaciones.filter { it.preChequeoId in idsVisibles }.associateBy { it.preChequeoId }
    }
    val ruta = entrada?.destination?.route

    LaunchedEffect(usuario?.rol, restaurando, ruta) {
        if (restaurando || ruta == null) return@LaunchedEffect
        if (usuario == null && ruta != "login") {
            nav.navigate("login") { popUpTo(nav.graph.id) { inclusive = true } }
        } else if (usuario != null && ruta == "login") {
            nav.navigate("dashboard") { popUpTo("login") { inclusive = true } }
        }
    }

    LaunchedEffect(usuario?.rol, conectividad) {
        val rol = usuario?.rol
        if (rol != null && conectividad) {
            app.repositorio.actualizarDesdeServidor()
            catalogoVm.actualizar(rol)
            climaVm.actualizar()
        }
    }

    NavHost(nav, startDestination = "login") {
        composable("login") {
            if (!restaurando) LoginScreen(sesion)
        }

        composable("dashboard") {
            val activo = usuario ?: return@composable
            val alertas by faenas.alertas.collectAsState()
            DashboardScreen(
                vm = viewModel(factory = Fabrica),
                nombreUsuario = activo.nombre,
                rolUsuario = activo.rol,
                onNuevo = { nav.navigate("catalogo?crear=true") },
                onHistorial = { nav.navigate("historial") },
                onSalir = sesion::salir,
                onCatalogo = { nav.navigate("catalogo") },
                onAlertas = { faenas.limpiarMensaje(); nav.navigate("alertas") },
                enLinea = conectividad,
                pendientes = estados.values.count { it.estado == EstadoSincronizacion.PENDIENTE },
                erroresSync = estados.values.count {
                    it.estado == EstadoSincronizacion.ERROR || it.estado == EstadoSincronizacion.CONFLICTO
                },
                alertasPendientes = alertas.count {
                    it.preChequeoId in idsVisibles && it.postInmersion && it.revisadaPor == null
                },
                clima = clima,
                onActualizarClima = climaVm::actualizar,
                onSincronizar = { faenas.reintentar() },
            )
        }

        composable(
            "catalogo?crear={crear}",
            listOf(navArgument("crear") {
                type = NavType.BoolType
                defaultValue = false
            })
        ) { destino ->
            val activo = usuario ?: return@composable
            val catalogo by catalogoVm.catalogo.collectAsState()
            val desactualizado by catalogoVm.desactualizado.collectAsState()
            CatalogoScreen(
                catalogo,
                puedeCrear = activo.rol != Rol.JEFE && destino.arguments?.getBoolean("crear") == true,
                catalogoLocal = !conectividad || desactualizado,
                registros = visibles,
                onSeleccionar = { faena, buzo ->
                    val centro = catalogo.centros.firstOrNull { it.id == faena.centroId }?.nombre
                    if (centro != null) {
                        val args = listOf(faena.id, centro, buzo.id, buzo.nombre).joinToString("/") { Uri.encode(it) }
                        nav.navigate("nuevo/$args/${buzo.edad}")
                    }
                },
                onVolver = { nav.popBackStack() }
            )
        }

        composable("historial") {
            val activo = usuario ?: return@composable
            HistorialScreen(
                vm = viewModel(factory = Fabrica),
                puedeCrear = activo.rol != Rol.JEFE,
                rol = activo.rol,
                estados = estados,
                enLinea = conectividad,
                onReintentar = faenas::reintentar,
                onNuevo = { nav.navigate("catalogo?crear=true") },
                onDetalle = { id -> faenas.limpiarMensaje(); nav.navigate("detalle/$id") },
                onVolver = { nav.popBackStack() }
            )
        }

        composable(rutaNuevo, argumentosNuevo) { destino ->
            val activo = usuario?.takeUnless { it.rol == Rol.JEFE } ?: return@composable
            val datos = destino.arguments ?: return@composable
            val vm: NuevoViewModel = viewModel(factory = Fabrica)
            val catalogoNuevo by catalogoVm.catalogo.collectAsState()
            LaunchedEffect(datos, catalogoNuevo) {
                val faenaId = datos.getString("faenaId").orEmpty()
                val buzoId = datos.getString("buzoId").orEmpty()
                val centroId = catalogoNuevo.faenas.firstOrNull { it.id == faenaId }?.centroId.orEmpty()
                val ficha = catalogoNuevo.buzos.firstOrNull { it.id == buzoId }
                val bloqueos = if (ficha == null) {
                    listOf("El buzo no está en el catálogo.")
                } else {
                    Elegibilidad.motivos(ficha, centroId, datos.getString("centro").orEmpty())
                }
                vm.seleccionarFaena(
                    faenaId, datos.getString("centro").orEmpty(),
                    buzoId, datos.getString("buzo").orEmpty(), datos.getInt("edad"), bloqueos
                )
            }
            NuevoScreen(
                vm, activo,
                buzosEmergencia = catalogoNuevo.buzos,
                sugerenciaPuerto = clima.clima?.let { PuertoCapitania.sugerir(it.rafagas, it.codigo) },
                onGuardado = { id ->
                    nav.navigate("detalle/$id") { popUpTo(rutaNuevo) { inclusive = true } }
                },
                onVolver = { nav.popBackStack() }
            )
        }

        composable("detalle/{id}", argumentoRegistro) { destino ->
            val activo = usuario ?: return@composable
            val id = destino.arguments?.getInt("id") ?: return@composable
            val registro = visibles.find { it.id == id } ?: return@composable
            val bitacoras by faenas.bitacoras.collectAsState()
            val procesando by faenas.procesando.collectAsState()
            val mensaje by faenas.mensaje.collectAsState()
            val estado = estados[id]
            val puedeAprobar = activo.rol == Rol.SUPERVISOR && estado.faseConfirmada(FaseFaena.BORRADOR) &&
                registro.resultado == Resultado.CUMPLE && !procesando
            val puedeIniciar = activo.rol == Rol.SUPERVISOR && estado.faseConfirmada(FaseFaena.APROBADA) && !procesando
            val puedeAbrirBitacora = bitacoras.any { it.preChequeoId == id.toString() } ||
                activo.rol == Rol.SUPERVISOR && estado.faseConfirmada(FaseFaena.EN_CURSO)
            DetalleScreen(
                vm = viewModel(factory = Fabrica),
                bitacora = bitacoras.find { it.preChequeoId == id.toString() },
                onAprobar = if (puedeAprobar) ({ faenas.aprobar(id, activo) }) else null,
                onIniciar = if (puedeIniciar) ({ faenas.iniciar(id, activo) }) else null,
                onBitacora = if (puedeAbrirBitacora) ({
                    faenas.limpiarMensaje()
                    nav.navigate("bitacora/$id")
                }) else null,
                mensajeOperacion = mensaje,
                onSincronizar = if (conectividad) ({ faenas.reintentar() }) else null,
                onVolver = { faenas.limpiarMensaje(); nav.popBackStack() }
            )
        }

        composable("bitacora/{id}", argumentoRegistro) { destino ->
            val activo = usuario ?: return@composable
            val id = destino.arguments?.getInt("id") ?: return@composable
            val bitacoras by faenas.bitacoras.collectAsState()
            val procesando by faenas.procesando.collectAsState()
            val mensaje by faenas.mensaje.collectAsState()
            val registro = visibles.find { it.id == id } ?: return@composable
            val bitacora = bitacoras.find { it.preChequeoId == id.toString() }
            val estado = estados[id]
            BitacoraScreen(
                registro, bitacora, estado,
                puedeRegistrar = activo.rol == Rol.SUPERVISOR && estado.faseConfirmada(FaseFaena.EN_CURSO),
                procesando, mensaje,
                onGuardar = { mediciones, origen, observaciones ->
                    faenas.guardarBitacora(registro, activo, mediciones, origen, observaciones)
                },
                onVolver = { nav.popBackStack() }
            )
        }

        composable("alertas") {
            val activo = usuario ?: return@composable
            val alertas by faenas.alertas.collectAsState()
            val procesando by faenas.procesando.collectAsState()
            val mensaje by faenas.mensaje.collectAsState()
            AlertasScreen(
                alertas.filter { it.preChequeoId in idsVisibles }, estados,
                puedeRevisar = activo.rol == Rol.JEFE,
                procesando, mensaje,
                onRevisar = { id -> faenas.revisarAlertas(id, activo) },
                onDetalle = { id -> faenas.limpiarMensaje(); nav.navigate("detalle/$id") },
                onVolver = { nav.popBackStack() }
            )
        }
    }
}

private fun Sincronizacion?.faseConfirmada(fase: FaseFaena): Boolean =
    this?.fase == fase && estado == EstadoSincronizacion.SINCRONIZADO
