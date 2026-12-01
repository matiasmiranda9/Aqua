package cl.duoc.aquacheck

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.aquacheck.model.CHECKLIST
import cl.duoc.aquacheck.model.EquipoEvidencia
import cl.duoc.aquacheck.model.Estado
import cl.duoc.aquacheck.model.Resultado
import cl.duoc.aquacheck.model.Rol
import cl.duoc.aquacheck.model.Usuario
import cl.duoc.aquacheck.ui.screens.FormularioPreChequeo
import cl.duoc.aquacheck.ui.theme.AquaTheme
import cl.duoc.aquacheck.viewmodel.FotoEquipoUi
import cl.duoc.aquacheck.viewmodel.NuevoUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PreChequeoInstrumentedTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun unaFallaDelCompresorCambiaDeVerdeARojoYBloqueaCierre() {
        val supervisor = Usuario("Supervisor simulado", Rol.SUPERVISOR)
        val registro = NuevoUiState(
            faenaId = "fc-101",
            centro = "Centro Calbuco",
            buzoId = "bz-01",
            buzo = "Alicia Rojas",
            edad = 34,
            imc = "23.5",
            examenVigente = true,
            puntajeCalbuco = "85",
            encuestaRespondida = true,
            estados = List(CHECKLIST.size) { Estado.CUMPLE },
            fotosEquipos = EquipoEvidencia.entries.associateWith { FotoEquipoUi("file:///simulacion.jpg", 1) },
            sistolica = "120",
            diastolica = "80",
            saturacion = "98",
            temperatura = "36.5",
            frecuenciaCardiaca = "75",
            glicemia = "95",
            rangoProfundidad = cl.duoc.aquacheck.domain.RangoProfundidad.R11_20,
            emergenciaId = "bz-02",
            emergencia = "Martín Soto",
            emergenciaListo = true
        )
        compose.setContent {
            var datos by remember { mutableStateOf(registro) }
            AquaTheme {
                FormularioPreChequeo(
                    ui = datos,
                    usuario = supervisor,
                    actualizar = { cambio -> datos = datos.cambio() },
                    cambiarEstado = { indice, estado ->
                        datos = datos.copy(estados = datos.estados.toMutableList().apply { set(indice, estado) })
                    },
                    guardar = { check(!it) }
                )
            }
        }

        compose.onNodeWithText(Resultado.CUMPLE.texto).assertIsDisplayed()
        compose.onNodeWithTag("cerrar-prechequeo").assertIsEnabled()
        compose.onNodeWithText("Checklist de seguridad").performScrollTo().performClick()

        val compresor = CHECKLIST.indexOfFirst { it.evidencia == EquipoEvidencia.FILTROS }
        compose.onNodeWithTag("equipo-$compresor-NO_CUMPLE").performScrollTo().performClick()

        compose.onNodeWithText("No se puede cerrar la faena.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(Resultado.REQUIERE_REVISION.texto).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("cerrar-prechequeo").assertIsNotEnabled()
        compose.onNodeWithTag("guardar-registro").assertIsEnabled()
    }
}
