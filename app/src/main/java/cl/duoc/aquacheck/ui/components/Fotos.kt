package cl.duoc.aquacheck.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

// Miniaturas de las fotos de evidencia (Coil carga la imagen desde su dirección).
@Composable
fun Fotos(fotos: List<String>) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        fotos.forEach { AsyncImage(model = it, contentDescription = "Evidencia", contentScale = ContentScale.Crop, modifier = Modifier.size(96.dp)) }
    }
}