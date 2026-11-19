package cl.duoc.aquacheck.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.automirrored.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Room
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.aquacheck.R
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.model.visiblePara
import cl.duoc.aquacheck.ui.theme.Ambar
import cl.duoc.aquacheck.ui.theme.Rojo
import cl.duoc.aquacheck.ui.theme.Verde
import cl.duoc.aquacheck.viewmodel.HistorialViewModel
import cl.duoc.aquacheck.weather.ClimaUi
import cl.duoc.aquacheck.weather.ClimaViewModel
import cl.duoc.aquacheck.weather.ConsultaClima
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val esquinasPanel = RoundedCornerShape(20.dp)
private val localeDashboard = Locale.forLanguageTag("es-CL")
private val diaCorto = DateTimeFormatter.ofPattern("EE", localeDashboard)
private val diaCompleto = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", localeDashboard)
private val horaClima = DateTimeFormatter.ofPattern("d MMM · HH:mm", localeDashboard)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    vm: HistorialViewModel,
    nombreUsuario: String,
    rolUsuario: Rol,
    onNuevo: () -> Unit,
    onHistorial: () -> Unit,
    onSalir: () -> Unit,
    onCatalogo: () -> Unit,
    onAlertas: () -> Unit,
    enLinea: Boolean = true,
    pendientes: Int = 0,
    erroresSync: Int = 0,
    alertasPendientes: Int = 0,
    onActualizar: (() -> Unit)? = null
) {
    val registrosTotales by vm.registros.collectAsStateWithLifecycle()
    val registros = remember(registrosTotales, rolUsuario) {
        registrosTotales.filter { it.visiblePara(rolUsuario) }
    }
    val hoy = LocalDate.now(zonaDashboard)
    val resumen = remember(registros, hoy) { resumenDashboard(registros, hoy) }
    val contexto = LocalContext.current.applicationContext
    val climaVm: ClimaViewModel = viewModel(factory = remember(contexto) { ClimaViewModel.fabrica(contexto) })
    val clima by climaVm.estado.collectAsStateWithLifecycle()
    LaunchedEffect(enLinea) { if (enLinea) climaVm.actualizar() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("AquaCheck", fontWeight = FontWeight.Bold)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                actions = {
                    IconButton(onClick = onSalir) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = "Cerrar sesión")
                    }
                }
            )
        }
    ) { insets ->
        Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 700.dp).fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { PortadaDashboard(nombreUsuario, rolUsuario) }
                item { EstadoConexion(enLinea, pendientes, erroresSync, onActualizar) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Operaciones",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (rolUsuario != Rol.JEFE) {
                                AccionDashboard("Nuevo prechequeo", Icons.AutoMirrored.Outlined.PlaylistAddCheck, onNuevo, Modifier.weight(1f), principal = true)
                            }
                            AccionDashboard("Centros y faenas", Icons.Outlined.Room, onCatalogo, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AccionDashboard("Historial", Icons.Outlined.History, onHistorial, Modifier.weight(1f))
                            AccionDashboard(
                                if (alertasPendientes > 0) "Alertas ($alertasPendientes)" else "Alertas",
                                Icons.Outlined.Notifications,
                                onAlertas,
                                Modifier.weight(1f)
                            )
                        }
                    }
                }
                item { PanelPrechequeos(resumen) }
                item { PanelClima(clima, enLinea, climaVm::actualizar) }
            }
        }
    }
}

@Composable
private fun PortadaDashboard(nombre: String, rol: Rol) {
    val perfil = when (rol.name) {
        "SUPERVISOR" -> "Supervisión de faena"
        "JEFE" -> "Jefatura de centro"
        else -> "Perfil de buzo"
    }
    Box(
        Modifier.fillMaxWidth().heightIn(min = 170.dp).clip(esquinasPanel)
            .background(Color(0xFF102E40))
    ) {
        Image(
            painterResource(R.drawable.dashboard_faena),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.horizontalGradient(
                    listOf(Color(0xF00A2331), Color(0xCF0B2737), Color(0x320B2636))
                )
            )
        )
        Column(
            Modifier.align(Alignment.CenterStart).padding(20.dp).fillMaxWidth(0.84f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(perfil, style = MaterialTheme.typography.labelLarge, color = Color(0xFFA9DCD8))
            Text(
                if (nombre.isBlank()) "Panel de faenas" else "Hola, $nombre",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun EstadoConexion(enLinea: Boolean, pendientes: Int, errores: Int, onActualizar: (() -> Unit)?) {
    val paleta = MaterialTheme.colorScheme
    val color = when {
        errores > 0 -> Rojo
        !enLinea || pendientes > 0 -> Ambar
        else -> paleta.secondary
    }
    val icono = when {
        errores > 0 -> Icons.Outlined.ErrorOutline
        !enLinea -> Icons.Outlined.CloudOff
        pendientes > 0 -> Icons.Outlined.Sync
        else -> Icons.Outlined.CloudDone
    }
    val estado = when {
        !enLinea -> "Modo offline"
        errores > 0 -> "Revisar sincronización"
        pendientes > 0 -> "Pendiente de sincronizar"
        else -> "En línea"
    }
    val detalle = listOfNotNull(
        when (pendientes) {
            0 -> null
            1 -> "1 registro pendiente"
            else -> "$pendientes registros pendientes"
        },
        when (errores) {
            0 -> null
            1 -> "1 registro con error o conflicto"
            else -> "$errores registros con error o conflicto"
        }
    ).joinToString(" · ")
    Surface(
        color = paleta.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(21.dp))
            Column(Modifier.weight(1f)) {
                Text(estado, style = MaterialTheme.typography.labelLarge, color = color)
                if (detalle.isNotBlank()) Text(detalle, style = MaterialTheme.typography.bodySmall)
            }
            if (onActualizar != null) {
                TextButton(onClick = onActualizar, enabled = enLinea, modifier = Modifier.widthIn(max = 150.dp)) {
                    Text("Actualizar registros")
                }
            }
        }
    }
}

@Composable
private fun AccionDashboard(
    texto: String,
    icono: ImageVector,
    accion: () -> Unit,
    modifier: Modifier,
    principal: Boolean = false
) {
    val paleta = MaterialTheme.colorScheme
    Card(
        onClick = accion,
        modifier = modifier.heightIn(min = 80.dp),
        shape = RoundedCornerShape(16.dp),
        border = if (principal) null else BorderStroke(1.dp, paleta.outlineVariant),
        colors = CardDefaults.cardColors(
            containerColor = if (principal) paleta.primary else paleta.surface,
            contentColor = if (principal) paleta.onPrimary else paleta.onSurface
        )
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icono, contentDescription = null, tint = if (principal) Color(0xFFA9DCD8) else paleta.secondary)
            Text(texto, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun PanelPrechequeos(resumen: ResumenDashboard) {
    val paleta = MaterialTheme.colorScheme
    Card(
        shape = esquinasPanel,
        border = BorderStroke(1.dp, paleta.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = paleta.surface)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Prechequeos registrados", style = MaterialTheme.typography.titleMedium)
                    val vinculadas = when (resumen.faenas) {
                        0 -> "Sin faenas vinculadas"
                        1 -> "1 faena con prechequeo"
                        else -> "${resumen.faenas} faenas con prechequeo"
                    }
                    Text(vinculadas, style = MaterialTheme.typography.bodySmall, color = paleta.onSurfaceVariant)
                }
                Text(resumen.total.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            Text("Semáforo académico", style = MaterialTheme.typography.bodySmall, color = paleta.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IndicadorSemaforo("Verde", resumen.verdes, Verde, Color(0xFFE3F1E6), Icons.Outlined.CheckCircle, Modifier.weight(1f))
                IndicadorSemaforo("Amarillo", resumen.amarillos, Ambar, Color(0xFFFFF2D7), Icons.Outlined.WarningAmber, Modifier.weight(1f))
                IndicadorSemaforo("Rojo", resumen.rojos, Rojo, Color(0xFFF9E8E9), Icons.Outlined.ErrorOutline, Modifier.weight(1f))
            }
            Text("Registros por día · últimos 7 días", style = MaterialTheme.typography.labelLarge, color = paleta.onSurfaceVariant)
            GraficoSemanal(resumen.semana)
        }
    }
}

@Composable
private fun IndicadorSemaforo(
    texto: String,
    cantidad: Int,
    color: Color,
    fondo: Color,
    icono: ImageVector,
    modifier: Modifier
) {
    Surface(modifier, color = fondo, contentColor = color, shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.padding(horizontal = 7.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(icono, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(cantidad.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(texto, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun GraficoSemanal(dias: List<DiaDashboard>) {
    val maximo = dias.maxOf { it.cantidad }.coerceAtLeast(1)
    val paleta = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        dias.forEach { dia ->
            val cantidad = if (dia.cantidad == 1) "1 registro" else "${dia.cantidad} registros"
            val etiqueta = "${dia.fecha.format(diaCompleto)}, $cantidad"
            Column(
                modifier = Modifier.weight(1f).clearAndSetSemantics { contentDescription = etiqueta },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(dia.cantidad.toString(), style = MaterialTheme.typography.labelSmall, color = paleta.onSurfaceVariant)
                Box(
                    modifier = Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(4.dp)).background(paleta.surfaceContainer),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    if (dia.cantidad > 0) Box(
                        Modifier.fillMaxWidth().fillMaxHeight(dia.cantidad.toFloat() / maximo)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(paleta.secondary)
                    )
                }
                Text(dia.fecha.format(diaCorto).removeSuffix("."), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun PanelClima(estado: ClimaUi, enLinea: Boolean, actualizar: () -> Unit) {
    val paleta = MaterialTheme.colorScheme
    val clima = estado.clima
    Card(
        shape = esquinasPanel,
        colors = CardDefaults.cardColors(containerColor = paleta.primaryContainer, contentColor = paleta.onPrimaryContainer)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Tiempo en Calbuco", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val mensaje = when {
                        clima != null && (!enLinea || estado.consulta == ConsultaClima.ERROR) ->
                            "Última consulta guardada · ${clima.horaLocal.format(horaClima)}"
                        clima != null -> "${clima.condicion} · ${clima.horaLocal.format(horaClima)}"
                        !enLinea -> "Sin datos guardados"
                        estado.consulta == ConsultaClima.ERROR -> "Consulta no disponible"
                        else -> "Consultando condiciones"
                    }
                    Text(mensaje, style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = actualizar, enabled = enLinea && estado.consulta != ConsultaClima.ACTUALIZANDO) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Actualizar tiempo en Calbuco")
                }
            }
            if (clima != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LecturaClima("Temperatura", valorClima(clima.temperatura, "°C"), Icons.Outlined.Thermostat, Modifier.weight(1f))
                    LecturaClima("Viento", valorClima(clima.viento, "km/h"), Icons.Outlined.Air, Modifier.weight(1f))
                    LecturaClima("Ráfagas", valorClima(clima.rafagas, "km/h"), Icons.Outlined.Air, Modifier.weight(1f))
                }
            }
            Text(
                "Open-Meteo · información contextual para la planificación",
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

private fun valorClima(valor: Double, unidad: String): String =
    String.format(localeDashboard, "%.1f %s", valor, unidad)

@Composable
private fun LecturaClima(etiqueta: String, valor: String, icono: ImageVector, modifier: Modifier) {
    Column(modifier) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(4.dp))
        Text(valor, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text(etiqueta, style = MaterialTheme.typography.labelSmall)
    }
}
