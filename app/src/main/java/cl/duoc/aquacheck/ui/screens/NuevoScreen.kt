package cl.duoc.aquacheck.ui.screens

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.PREGUNTAS_SALUD
import cl.duoc.aquacheck.ui.components.Campo
import cl.duoc.aquacheck.ui.components.Fotos
import cl.duoc.aquacheck.ui.components.ItemChecklist
import cl.duoc.aquacheck.ui.components.SemaforoSalud
import cl.duoc.aquacheck.viewmodel.NuevoViewModel
import java.io.File

@Composable
fun rememberConexionInternet(): State<Boolean> {
    val contexto = LocalContext.current
    val estado = remember { mutableStateOf(false) }

    DisposableEffect(contexto) {
        val cm = contexto.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { estado.value = true }
            override fun onLost(network: Network) { estado.value = false }
        }
        cm.registerDefaultNetworkCallback(callback)

        val redActual = cm.activeNetwork
        val capacidades = cm.getNetworkCapabilities(redActual)
        estado.value = capacidades?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        onDispose { cm.unregisterNetworkCallback(callback) }
    }
    return estado
}

@Composable
fun SeccionExpandible(titulo: String, expandidoInicial: Boolean = false, contenido: @Composable () -> Unit) {
    var expandido by remember { mutableStateOf(expandidoInicial) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandido = !expandido }
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(if (expandido) "▲" else "▼", color = MaterialTheme.colorScheme.primary)
            }
            AnimatedVisibility(visible = expandido) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    contenido()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuevoScreen(vm: NuevoViewModel, supervisor: String, onVolver: () -> Unit) {
    val ui by vm.ui.collectAsState()
    val contexto = LocalContext.current
    var uriFotoTemporal by remember { mutableStateOf<Uri?>(null) }
    val hayInternet by rememberConexionInternet()

    LaunchedEffect(ui.guardado) { if (ui.guardado) onVolver() }

    val selectorGaleria = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { contexto.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        vm.actualizar { copy(fotos = fotos + uris.map { it.toString() }) }
    }

    val selectorCamara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { exito ->
        if (exito && uriFotoTemporal != null) {
            vm.actualizar { copy(fotos = fotos + uriFotoTemporal.toString()) }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        topBar = {
            TopAppBar(
                title = { Text("Nuevo pre-chequeo", color = Color.White) },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (hayInternet) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                        border = BorderStroke(1.dp, if (hayInternet) Color(0xFF4CAF50) else Color(0xFFF44336)),
                        modifier = Modifier.padding(end = 16.dp)
                    ) {
                        Text(
                            text = if (hayInternet) "Conectado" else "Sin Red",
                            color = if (hayInternet) Color(0xFF2E7D32) else Color(0xFFC62828),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            SeccionExpandible(titulo = "Datos de la faena", expandidoInicial = true) {
                Campo(ui.rut, { vm.cambiarRut(it) }, "RUT del Buzo (Ej: 11111111-1)")
                Campo(ui.centro, { vm.actualizar { copy(centro = it) } }, "Centro de operación")
                Campo(ui.buzo, { vm.actualizar { copy(buzo = it) } }, "Nombre del Buzo")
                Text("Supervisor responsable: $supervisor")
            }

            SeccionExpandible(titulo = "Checklist de Seguridad") {
                CHECKLIST.forEachIndexed { i, item ->
                    ItemChecklist(item, ui.estados[i]) { nuevo ->
                        vm.actualizar { copy(estados = estados.toMutableList().also { it[i] = nuevo }) }
                    }
                }

                val necesitaObservacion = ui.estados.any { it.name == "NO_CUMPLE" || it.name == "OBSERVADO" }
                if (necesitaObservacion) {
                    Campo(ui.observaciones, { vm.actualizar { copy(observaciones = it) } }, "Observaciones generales")
                }
            }

            SeccionExpandible(titulo = "Parámetros de Salud") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Campo(ui.sistolica, { vm.actualizar { copy(sistolica = it) } }, "Sistólica", Modifier.weight(1f), numero = true)
                    Campo(ui.diastolica, { vm.actualizar { copy(diastolica = it) } }, "Diastólica", Modifier.weight(1f), numero = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Campo(ui.frecuenciaCardiaca, { vm.actualizar { copy(frecuenciaCardiaca = it) } }, "Frec. Cardíaca", Modifier.weight(1f), numero = true)
                    Campo(ui.saturacion, { vm.actualizar { copy(saturacion = it) } }, "Saturación O₂ %", Modifier.weight(1f), numero = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Campo(ui.temperatura, { vm.actualizar { copy(temperatura = it) } }, "Temperatura ºC", Modifier.weight(1f), numero = true)
                    Campo(ui.glicemia, { vm.actualizar { copy(glicemia = it) } }, "Glicemia", Modifier.weight(1f), numero = true)
                }
            }

            SeccionExpandible(titulo = "Encuesta de Riesgo") {
                PREGUNTAS_SALUD.forEach { pregunta ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = pregunta in ui.alertas,
                            onCheckedChange = { vm.actualizar { copy(alertas = if (pregunta in alertas) alertas - pregunta else alertas + pregunta) } }
                        )
                        Text(pregunta)
                    }
                }
            }

            SeccionExpandible(titulo = "Evidencias Fotográficas") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { selectorGaleria.launch(arrayOf("image/*")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Galería") }

                    Button(
                        onClick = {
                            uriFotoTemporal = crearUriFotoTemporal(contexto)
                            uriFotoTemporal?.let { selectorCamara.launch(it) }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Tomar Foto") }
                }
                Fotos(ui.fotos)
            }

            ui.salud?.let { SemaforoSalud(it) }
            ui.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(
                onClick = { vm.guardar(supervisor) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 16.dp)
            ) {
                Text("Guardar Registro")
            }
        }
    }
}

fun crearUriFotoTemporal(context: Context): Uri {
    val carpeta = File(context.cacheDir, "images").apply { mkdirs() }
    val archivo = File.createTempFile("IMG_", ".jpg", carpeta)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
}