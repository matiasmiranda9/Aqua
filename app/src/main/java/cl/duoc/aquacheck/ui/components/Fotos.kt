package cl.duoc.aquacheck.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@Composable
fun Fotos(fotos: List<String>) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        fotos.forEach {
            AsyncImage(
                model = it,
                contentDescription = "Evidencia",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(96.dp).clip(RoundedCornerShape(12.dp))
            )
        }
    }
}

@Composable
fun CompararFotos(actual: String?, referencia: String?, equipo: String) {
    if (actual == null && referencia == null) return
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        actual?.let { FotoComparacion(it, "Actual", equipo, Modifier.weight(1f)) }
        referencia?.let { FotoComparacion(it, "Inspección anterior", equipo, Modifier.weight(1f)) }
    }
}

@Composable
private fun FotoComparacion(ruta: String, etiqueta: String, equipo: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AsyncImage(
            model = ruta,
            contentDescription = "$etiqueta · $equipo",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(128.dp).clip(RoundedCornerShape(12.dp))
        )
        Text(etiqueta, style = MaterialTheme.typography.labelMedium)
    }
}
