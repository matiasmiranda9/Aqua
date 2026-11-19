package cl.duoc.aquacheck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.aquacheck.navigation.AppNavigation
import cl.duoc.aquacheck.ui.theme.AquaTheme
import cl.duoc.aquacheck.viewmodel.Fabrica

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AquaTheme { AppNavigation(viewModel(factory = Fabrica)) }
        }
    }
}
