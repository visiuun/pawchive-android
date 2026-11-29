@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package pw.pawchive.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import pw.pawchive.app.data.BASE_URL
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.components.SettingsAction
import pw.pawchive.app.ui.components.SettingsGroup
import pw.pawchive.app.ui.components.SubScreen
import pw.pawchive.app.ui.components.tabBottomPadding
import pw.pawchive.app.ui.openUrl
import pw.pawchive.app.ui.vm.ExploreViewModel

@Composable
fun ExploreScreen(nav: NavHostController) {
    val vm: ExploreViewModel = viewModel()
    val context = LocalContext.current
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { vm.loadVersion() }
    fun err(m: String) { scope.launch { snack.showSnackbar(m) } }

    Box(Modifier.fillMaxSize()) {
        SubScreen("Explore", onBack = null) { m ->
            item {
                SettingsGroup("Posts", m) {
                    SettingsAction("Search posts", "Full-text search across the whole archive", Icons.Rounded.Search, MaterialShapes.Cookie9Sided, 0, 4, chevron = true) {
                        nav.navigate(Routes.search())
                    }
                    SettingsAction("Popular", "Top posts by day, week or month", Icons.Rounded.Whatshot, MaterialShapes.Sunny, 1, 4, chevron = true) {
                        nav.navigate(Routes.POPULAR)
                    }
                    SettingsAction("Tags", "Browse the most used tags", Icons.AutoMirrored.Rounded.Label, MaterialShapes.Cookie6Sided, 2, 4, chevron = true) {
                        nav.navigate(Routes.TAGS)
                    }
                    SettingsAction("Random post", if (vm.busy) "Rolling…" else "Jump to a random post", Icons.Rounded.Casino, MaterialShapes.Clover4Leaf, 3, 4) {
                        if (!vm.busy) vm.randomPost(onResult = { it?.let { (s, u, p) -> nav.navigate(Routes.post(s, u, p)) } }, onError = ::err)
                    }
                }
            }
            item {
                SettingsGroup("Creators", m) {
                    SettingsAction("Random creator", "Discover someone new", Icons.Rounded.Shuffle, MaterialShapes.Flower, 0, 2) {
                        if (!vm.busy) vm.randomCreator(onResult = { (s, id) -> nav.navigate(Routes.creator(s, id)) }, onError = ::err)
                    }
                    SettingsAction("DMs", "Archived direct messages from creators", Icons.Rounded.Forum, MaterialShapes.Cookie4Sided, 1, 2, chevron = true) {
                        nav.navigate(Routes.DMS)
                    }
                }
            }
            item {
                SettingsGroup("Tools", m) {
                    SettingsAction("Hash lookup", "Find a post by its file's SHA-256", Icons.Rounded.Fingerprint, MaterialShapes.Gem, 0, 2, chevron = true) {
                        nav.navigate(Routes.HASH)
                    }
                    SettingsAction("Importer", "Import your own keys on the website", Icons.Rounded.OpenInBrowser, MaterialShapes.Arch, 1, 2) {
                        openUrl(context, "$BASE_URL/importer")
                    }
                }
            }
            item {
                Text(
                    "Pawchive build ${vm.version ?: "…"}",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center, modifier = m,
                )
            }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(bottom = tabBottomPadding()))
    }
}
