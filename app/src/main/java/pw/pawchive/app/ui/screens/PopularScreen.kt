@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package pw.pawchive.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import pw.pawchive.app.data.AppSettings
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.components.ErrorView
import pw.pawchive.app.ui.components.LoadingView
import pw.pawchive.app.ui.components.PostGrid
import pw.pawchive.app.ui.vm.CreatorIndex
import pw.pawchive.app.ui.vm.PopularViewModel

@Composable
fun PopularScreen(nav: NavHostController, settings: AppSettings) {
    val vm: PopularViewModel = viewModel()
    val names by CreatorIndex.names.collectAsState()
    LaunchedEffect(Unit) { if (vm.page == null) vm.load(null, null) }
    val page = vm.page
    val period = vm.period ?: "day"

    Scaffold(
        topBar = { TopAppBar(title = { Text("Popular") }, navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } }) },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                listOf("day" to "Day", "week" to "Week", "month" to "Month").forEachIndexed { i, (p, label) ->
                    ToggleButton(
                        checked = period == p,
                        onCheckedChange = {
                            val href = when (p) { "day" -> page?.dayCurrent; "week" -> page?.weekCurrent; else -> page?.monthCurrent }
                            if (href != null) vm.navigate(href) else vm.load(null, p)
                        },
                        shapes = when (i) { 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes(); 2 -> ButtonGroupDefaults.connectedTrailingButtonShapes(); else -> ButtonGroupDefaults.connectedMiddleButtonShapes() },
                        modifier = Modifier.weight(1f),
                    ) { Text(label) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                val prev = when (period) { "day" -> page?.dayPrev; "week" -> page?.weekPrev; else -> page?.monthPrev }
                val next = when (period) { "day" -> page?.dayNext; "week" -> page?.weekNext; else -> page?.monthNext }
                FilledTonalIconButton(onClick = { vm.navigate(prev) }, enabled = prev != null) { Icon(Icons.Rounded.ChevronLeft, "Previous") }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(page?.heading?.removePrefix("Popular Posts for ") ?: "", style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                    if (!page?.rangeLabel.isNullOrBlank()) Text(page!!.rangeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                FilledTonalIconButton(onClick = { vm.navigate(next) }, enabled = next != null) { Icon(Icons.Rounded.ChevronRight, "Next") }
            }
            when {
                vm.loading -> LoadingView(label = "Ranking posts…")
                vm.error != null && vm.posts.isEmpty() -> ErrorView(vm.error!!, onRetry = { vm.load() })
                else -> PostGrid(
                    posts = vm.posts, settings = settings, isLoadingMore = vm.loadingMore, endReached = vm.endReached,
                    onLoadMore = { vm.loadMore() }, creatorNames = names,
                    onOpen = { nav.navigate(Routes.post(it.service, it.user, it.id)) },
                )
            }
        }
    }
}
