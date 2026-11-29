@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package pw.pawchive.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import pw.pawchive.app.data.BASE_URL
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.components.SectionHeader
import pw.pawchive.app.ui.openUrl
import pw.pawchive.app.ui.vm.ExploreViewModel

@Composable
private fun ExploreTile(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit, container: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surfaceContainer) {
    Card(onClick = onClick, shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = container), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun ExploreScreen(nav: NavHostController) {
    val vm: ExploreViewModel = viewModel()
    val context = LocalContext.current
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    LaunchedEffect(Unit) { vm.loadVersion() }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = { TopAppBar(title = { Text("Explore") }, scrollBehavior = scroll) },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Posts")
            ExploreTile(Icons.Default.Search, "Search posts", "Full-text search across the whole archive", { nav.navigate(Routes.search()) })
            ExploreTile(Icons.Default.Whatshot, "Popular", "Top posts by day, week or month", { nav.navigate(Routes.POPULAR) }, MaterialTheme.colorScheme.primaryContainer)
            ExploreTile(Icons.Default.Label, "Tags", "Browse the most used tags", { nav.navigate(Routes.TAGS) })
            ExploreTile(Icons.Default.Casino, "Random post", if (vm.busy) "Rolling…" else "Jump to a random post", {
                if (!vm.busy) vm.randomPost(
                    onResult = { it?.let { (s, u, p) -> nav.navigate(Routes.post(s, u, p)) } },
                    onError = { m -> scope.launch { snack.showSnackbar(m) } },
                )
            })
            SectionHeader("Creators")
            ExploreTile(Icons.Default.Shuffle, "Random creator", "Discover someone new", {
                if (!vm.busy) vm.randomCreator(
                    onResult = { (s, id) -> nav.navigate(Routes.creator(s, id)) },
                    onError = { m -> scope.launch { snack.showSnackbar(m) } },
                )
            })
            ExploreTile(Icons.Default.Forum, "DMs", "Archived direct messages from creators", { nav.navigate(Routes.DMS) })
            SectionHeader("Tools")
            ExploreTile(Icons.Default.Fingerprint, "Hash lookup", "Find a post by its file's SHA-256", { nav.navigate(Routes.HASH) })
            ExploreTile(Icons.Default.OpenInBrowser, "Importer", "Import your own keys on the website", { openUrl(context, "$BASE_URL/importer") })
            Spacer(Modifier.height(8.dp))
            Text(
                "Pawchive build ${vm.version ?: "…"}",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
