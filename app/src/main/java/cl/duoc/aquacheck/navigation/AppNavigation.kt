package cl.duoc.aquacheck.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.ui.screens.DashboardScreen
import cl.duoc.aquacheck.ui.screens.DetalleScreen
import cl.duoc.aquacheck.ui.screens.HistorialScreen
import cl.duoc.aquacheck.ui.screens.LoginScreen
import cl.duoc.aquacheck.ui.screens.NuevoScreen
import cl.duoc.aquacheck.viewmodel.Fabrica
import cl.duoc.aquacheck.viewmodel.SesionViewModel

@Composable
fun AppNavigation(sesion: SesionViewModel) {
    val nav = rememberNavController()
    val usuario by sesion.usuario.collectAsState()

    NavHost(nav, startDestination = "login") {
        composable("login") {
            // popUpTo borra el login de la pila: "atrás" ya no vuelve a él
            // Ahora redirige al dashboard, no al historial.
            LoginScreen(sesion) { nav.navigate("dashboard") { popUpTo("login") { inclusive = true } } }
        }

        composable("dashboard") {
            // Validación de seguridad para que la app no colapse si el usuario es null por alguna razón
            val rolActual = usuario?.rol ?: return@composable

            DashboardScreen(
                vm = viewModel(factory = Fabrica),
                nombreUsuario = usuario?.nombre.orEmpty(),
                rolUsuario = rolActual,
                onNuevo = { nav.navigate("nuevo") },
                onHistorial = { nav.navigate("historial") },
                onSalir = { sesion.salir(); nav.navigate("login") { popUpTo(0) } }
            )
        }

        composable("historial") {
            HistorialScreen(
                vm = viewModel(factory = Fabrica),
                puedeCrear = usuario?.rol == Rol.SUPERVISOR,
                onNuevo = { nav.navigate("nuevo") },
                onDetalle = { nav.navigate("detalle/$it") },
                onVolver = { nav.popBackStack() } // Simplemente vuelve atrás al Dashboard
            )
        }

        composable("nuevo") {
            NuevoScreen(viewModel(factory = Fabrica), usuario?.nombre.orEmpty()) { nav.popBackStack() }
        }

        composable("detalle/{id}", arguments = listOf(navArgument("id") { type = NavType.IntType })) {
            DetalleScreen(viewModel(factory = Fabrica)) { nav.popBackStack() }
        }
    }
}