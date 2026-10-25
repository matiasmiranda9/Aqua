package cl.duoc.aquacheck.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.viewmodel.HistorialViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    vm: HistorialViewModel,
    nombreUsuario: String,
    rolUsuario: Rol,
    onNuevo: () -> Unit,
    onHistorial: () -> Unit,
    onSalir: () -> Unit
) {
    // Escuchamos los registros de la base de datos para los indicadores
    val registros by vm.registros.collectAsState()

    // Calculamos indicadores
    val total = registros.size
    val requiereAtencion = registros.count { it.resultado != Resultado.CUMPLE }
    val completados = registros.count { it.resultado == Resultado.CUMPLE }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AquaCheck Buceo") },
                actions = { TextButton(onClick = onSalir) { Text("Cerrar sesión") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tarjeta de Bienvenida
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Hola, $nombreUsuario", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Rol: ${rolUsuario.name}", style = MaterialTheme.typography.bodyLarge)
                }
            }

            Text("Resumen de Operaciones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            // Tarjetas de Indicadores (Métricas)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IndicadorCard(titulo = "Total\nRegistros", valor = total.toString(), modifier = Modifier.weight(1f))
                IndicadorCard(titulo = "Cumplen\nOK", valor = completados.toString(), modifier = Modifier.weight(1f))
                IndicadorCard(titulo = "Requieren\nAtención", valor = requiereAtencion.toString(), modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.weight(1f)) // Empuja los botones hacia abajo

            // Botones de Acción
            if (rolUsuario == Rol.SUPERVISOR) {
                Button(onClick = onNuevo, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Text("Nuevo Pre-chequeo", style = MaterialTheme.typography.titleMedium)
                }
            }
            OutlinedButton(onClick = onHistorial, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text("Ver Historial Completo", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

// Componente para las tarjetitas numéricas
@Composable
fun IndicadorCard(titulo: String, valor: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(valor, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(titulo, style = MaterialTheme.typography.bodyMedium, maxLines = 2, textAlign = TextAlign.Center)
        }
    }
}