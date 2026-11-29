@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package pw.pawchive.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import pw.pawchive.app.data.Creator
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.components.CreatorAvatar
import pw.pawchive.app.ui.components.EmptyView
import pw.pawchive.app.ui.components.ErrorView
import pw.pawchive.app.ui.components.HtmlContent
import pw.pawchive.app.ui.components.InlineLoading
import pw.pawchive.app.ui.components.LoadingView
import pw.pawchive.app.ui.components.ServiceBadge
import pw.pawchive.app.ui.openUrl
import pw.pawchive.app.ui.vm.DmsViewModel

@Composable
fun DmsScreen(nav: NavHostController) {
    val vm: DmsViewModel = viewModel()
    val context = LocalContext.current
    LaunchedEffect(Unit) { vm.load() }
    val state = rememberLazyListState()
    val shouldLoad by remember { derivedStateOf { val last = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0; last >= vm.dms.size - 6 && vm.dms.isNotEmpty() } }
    LaunchedEffect(state) { snapshotFlow { shouldLoad }.distinctUntilChanged().filter { it }.collect { vm.loadMore() } }

    Scaffold(
        topBar = { TopAppBar(title = { Text("DMs") }, navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } }) },
    ) { pad ->
        when {
            vm.loading -> LoadingView(Modifier.padding(pad))
            vm.error != null && vm.dms.isEmpty() -> ErrorView(vm.error!!, Modifier.padding(pad), onRetry = { vm.load() })
            vm.dms.isEmpty() -> EmptyView("No DMs archived yet", Modifier.padding(pad))
            else -> LazyColumn(state = state, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(pad).fillMaxSize()) {
                itemsIndexed(vm.dms) { _, d ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.clickable { nav.navigate(Routes.creator(d.service, d.userId)) }, verticalAlignment = Alignment.CenterVertically) {
                                CreatorAvatar(Creator(id = d.userId, name = d.user, service = d.service), 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(d.user, style = MaterialTheme.typography.titleSmall)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ServiceBadge(d.service)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Added ${d.added}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            HtmlContent(d.contentHtml, onLink = { openUrl(context, it, nav) })
                        }
                    }
                }
                if (vm.loadingMore) item { InlineLoading() }
            }
        }
    }
}
