package cl.duoc.aquacheck.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.R
import cl.duoc.aquacheck.viewmodel.SesionViewModel

@Composable
fun LoginScreen(vm: SesionViewModel) {
    val usuario by vm.rut.collectAsState()
    val clave by vm.clave.collectAsState()
    val error by vm.error.collectAsState()
    val paleta = MaterialTheme.colorScheme

    Scaffold { insets ->
        Box(
            Modifier.padding(insets).fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth().imePadding(),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Box(
                        Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(24.dp))
                            .background(paleta.primary)
                    ) {
                        Image(
                            painterResource(R.drawable.dashboard_faena),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            Modifier.matchParentSize().background(
                                Brush.horizontalGradient(listOf(Color(0xF30A2331), Color(0x810A2331), Color(0x3C0A2331)))
                            )
                        )
                        Column(
                            Modifier.align(Alignment.CenterStart).padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text("AquaCheck", style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Control de faenas de buceo", style = MaterialTheme.typography.bodyLarge, color = Color(0xFFCFEEEA))
                        }
                    }
                }
                item {
                    Surface(
                        color = paleta.surface,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Iniciar sesión", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = usuario,
                                onValueChange = vm::cambiarRut,
                                label = { Text("Usuario") },
                                leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                                singleLine = true,
                                isError = error != null,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = clave,
                                onValueChange = vm::cambiarClave,
                                label = { Text("PIN") },
                                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                singleLine = true,
                                isError = error != null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            error?.let { mensaje ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = paleta.error, modifier = Modifier.size(18.dp))
                                    Text(mensaje, color = paleta.error, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Button(
                                onClick = { vm.entrar() },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("Ingresar")
                            }
                        }
                    }
                }
                item {
                    Surface(color = paleta.secondaryContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Acceso de demostración", style = MaterialTheme.typography.labelLarge, color = paleta.onSecondaryContainer)
                            Text("Usuarios buzo, supervisor o jefe · PIN 1234", style = MaterialTheme.typography.bodySmall, color = paleta.onSecondaryContainer)
                            Text("Uso académico para faenas simuladas.", style = MaterialTheme.typography.bodySmall, color = paleta.onSecondaryContainer)
                        }
                    }
                }
            }
        }
    }
}
