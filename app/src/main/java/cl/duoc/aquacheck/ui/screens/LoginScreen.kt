package cl.duoc.aquacheck.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import cl.duoc.aquacheck.R
import cl.duoc.aquacheck.viewmodel.SesionViewModel
import androidx.compose.ui.graphics.Color

@Composable
fun LoginScreen(vm: SesionViewModel, onExito: () -> Unit) {
    val r by vm.rut.collectAsState()
    val c by vm.clave.collectAsState()
    val error by vm.error.collectAsState()

    Scaffold (
        containerColor = Color.White
    ){ padding ->
        Column(
            Modifier
                .padding(padding)
                .padding(32.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Aquí agregamos tu logo
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "Logo AquaCheck",
                modifier = Modifier
                    .size(200.dp)
                    .padding(bottom = 24.dp)
            )

            OutlinedTextField(
                value = r,
                onValueChange = vm::cambiarRut,
                label = { Text("Usuario (Ej: supervisor / jefe)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = c,
                onValueChange = vm::cambiarClave,
                label = { Text("Contraseña (Ej: 1234)") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { if (vm.entrar()) onExito() },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Iniciar Sesión", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}