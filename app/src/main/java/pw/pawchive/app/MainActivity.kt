package pw.pawchive.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.flow.first
import pw.pawchive.app.data.AppSettings
import pw.pawchive.app.data.UpdateManager
import pw.pawchive.app.ui.PawNavHost
import pw.pawchive.app.ui.UpdateDialog
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.theme.PawchiveTheme

class MainActivity : ComponentActivity() {
    private var pendingDeepLink by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingDeepLink = intent?.dataString
        setContent {
            val settings by Graph.settings.settings.collectAsState(initial = AppSettings())
            PawchiveTheme(settings) {
                val nav = rememberNavController()
                PawNavHost(nav, settings)
                val update by UpdateManager.state.collectAsState()
                UpdateDialog(update, onUpdate = { UpdateManager.install(this@MainActivity) }, onLater = UpdateManager::dismiss)
                LaunchedEffect(Unit) {
                    // Read the stored value, not the initial default, before deciding to check.
                    UpdateManager.checkIfDue(this@MainActivity, Graph.settings.settings.first().autoUpdate)
                }
                val link = pendingDeepLink
                LaunchedEffect(link) {
                    if (link != null) {
                        Routes.fromWebUrl(link)?.let { nav.navigate(it) }
                        pendingDeepLink = null
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingDeepLink = intent.dataString
    }
}
