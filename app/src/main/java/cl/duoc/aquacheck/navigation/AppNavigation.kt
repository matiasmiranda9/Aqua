package cl.duoc.aquacheck.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.aquacheck.ui.screens.InicioScreen
import cl.duoc.aquacheck.ui.screens.LoginScreen
import cl.duoc.aquacheck.viewmodel.SesionViewModel

/** Nombres de las rutas. Las pantallas con id usan el patrón "ruta/{id}". */
object Rutas {
    const val LOGIN = "login"
    const val INICIO = "inicio"
    const val HISTORIAL = "historial"
    const val NUEVO = "nuevo"
    const val CHECKLIST = "checklist/{id}"
    const val SALUD = "salud/{id}"
    const val RESULTADO = "resultado/{id}"
    const val DETALLE = "detalle/{id}"
    const val POST = "post/{id}"

    fun checklist(id: Long) = "checklist/$id"
    fun salud(id: Long) = "salud/$id"
    fun resultado(id: Long) = "resultado/$id"
    fun detalle(id: Long) = "detalle/$id"
    fun post(id: Long) = "post/$id"
}

private val argumentoId = listOf(navArgument("id") { type = NavType.LongType })
private fun NavBackStackEntry.id(): Long = arguments?.getLong("id") ?: 0L

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val sesionVm: SesionViewModel = viewModel()
    val sesion by sesionVm.uiState.collectAsStateWithLifecycle()

    NavHost(navController = nav, startDestination = Rutas.LOGIN) {

        // LOGIN
        composable(Rutas.LOGIN) {
            LoginScreen(sesionVm) {
                nav.navigate(Rutas.INICIO) { popUpTo(Rutas.LOGIN) { inclusive = true } }
            }
        }

        // INICIO
        composable(Rutas.INICIO) {
            sesion.usuario?.let { usuario ->
                InicioScreen(
                    usuario = usuario,
                    onNuevo = { nav.navigate(Rutas.NUEVO) },
                    onHistorial = { nav.navigate(Rutas.HISTORIAL) { launchSingleTop = true } },
                    onDetalle = { id -> nav.navigate(Rutas.detalle(id)) },
                    onSalir = {
                        sesionVm.cerrarSesion()
                        nav.navigate(Rutas.LOGIN) {
                            popUpTo(0) { inclusive = true } // Limpia todo el historial al salir
                        }
                    }
                )
            }
        }

        // DETALLE (Ejemplo de pantalla con argumento ID)
        composable(
            route = Rutas.DETALLE,
            arguments = argumentoId
        ) { backStackEntry ->
            val id = backStackEntry.id()
            // DetalleScreen(id = id, onVolver = { nav.popBackStack() })
        }

        // Debes agregar el resto de las rutas que usan argumento id de la misma forma:
        // CHECKLIST, SALUD, RESULTADO, POST, HISTORIAL, NUEVO.
    }
}