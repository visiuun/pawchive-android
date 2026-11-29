@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package pw.pawchive.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import pw.pawchive.app.Graph
import pw.pawchive.app.data.AppSettings
import pw.pawchive.app.data.BASE_URL
import pw.pawchive.app.data.Creator
import pw.pawchive.app.data.formatDate
import pw.pawchive.app.data.relativeTime
import pw.pawchive.app.data.serviceLabel
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.components.CreatorAvatar
import pw.pawchive.app.ui.components.CreatorRow
import pw.pawchive.app.ui.components.EmptyView
import pw.pawchive.app.ui.components.ErrorView
import pw.pawchive.app.ui.components.HtmlContent
import pw.pawchive.app.ui.components.LoadingView
import pw.pawchive.app.ui.components.PostGrid
import pw.pawchive.app.ui.components.ServiceBadge
import pw.pawchive.app.ui.openUrl
import pw.pawchive.app.ui.shareText
import pw.pawchive.app.ui.vm.CreatorIndex
import pw.pawchive.app.ui.vm.CreatorViewModel

@Composable
fun CreatorScreen(nav: NavHostController, settings: AppSettings, service: String, id: String) {
    val vm: CreatorViewModel = viewModel(key = "creator/$service/$id")
    val names by CreatorIndex.names.collectAsState()
    val user by Graph.session.username.collectAsState()
    val context = LocalContext.current
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    val gridState = rememberLazyGridState()

    LaunchedEffect(service, id) {
        vm.setTagFilters(settings.hideTags, settings.onlyTags)
        vm.load(service, id)
    }
    val creator = vm.creator ?: Creator(id = id, name = names["$service/$id"] ?: "", service = service)
    val webUrl = "$BASE_URL/$service/user/$id"

    val tabs = buildList {
        add("Posts")
        if (vm.tags.isNotEmpty()) add("Tags")
        if (vm.announcements.isNotEmpty()) add("Announcements")
        if (vm.dms.isNotEmpty()) add("DMs")
        if (vm.fancards.isNotEmpty()) add("Fancards")
        if (vm.links.isNotEmpty()) add("Linked")
    }
    if (tab >= tabs.size) tab = 0

    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            TopAppBar(
                title = { Text(creator.name.ifBlank { id }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = { shareText(context, webUrl) }) { Icon(Icons.Rounded.Share, "Share") }
                    IconButton(onClick = { openUrl(context, creator.remoteUrl) }) { Icon(Icons.Rounded.OpenInNew, "Open on ${serviceLabel(service)}") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { pad ->
        val header: @Composable () -> Unit = {
            Column {
                // Banner + avatar
                Box(Modifier.fillMaxWidth().height(170.dp)) {
                    AsyncImage(
                        model = creator.bannerUrl, contentDescription = null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(130.dp).clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    )
                    Box(
                        Modifier.fillMaxWidth().height(130.dp).clip(MaterialTheme.shapes.large)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)))),
                    )
                    CreatorAvatar(creator, 84.dp, Modifier.align(Alignment.BottomStart).padding(start = 16.dp))
                    Row(Modifier.align(Alignment.BottomEnd).padding(end = 4.dp, bottom = 2.dp)) {
                        if (user != null) {
                            FilledTonalButton(onClick = { vm.toggleFavorite(service, id) { m -> scope.launch { snack.showSnackbar(m) } } }, enabled = !vm.favBusy) {
                                Icon(if (vm.isFavorite == true) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (vm.isFavorite == true) "Favorited" else "Favorite")
                            }
                        } else {
                            FilledTonalButton(onClick = { nav.navigate(Routes.LOGIN) }) { Icon(Icons.Rounded.FavoriteBorder, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Log in to favorite") }
                        }
                    }
                }
                Column(Modifier.padding(horizontal = 4.dp, vertical = 8.dp)) {
                    Text(creator.name.ifBlank { id }, style = MaterialTheme.typography.headlineSmall)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        ServiceBadge(service)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            buildString {
                                creator.publicId?.takeIf { it.isNotBlank() && it != creator.name }?.let { append("@$it · ") }
                                append("ID $id")
                            },
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(modifier = Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        creator.favorited?.let { Stat("$it", "favorites") }
                        creator.updated?.let { Stat(relativeTime(it), "updated") }
                        creator.indexed?.let { Stat(formatDate(it), "indexed") }
                    }
                    vm.profileError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium) }
                }
                if (tabs.size > 1) {
                    PrimaryScrollableTabRow(selectedTabIndex = tab, edgePadding = 0.dp, modifier = Modifier.padding(bottom = 8.dp)) {
                        tabs.forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
                    }
                }
                if (tabs[tab] == "Posts") {
                    OutlinedTextField(
                        value = vm.query, onValueChange = { vm.query = it },
                        placeholder = { Text("Search this creator's posts") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        trailingIcon = { if (vm.query.isNotEmpty()) IconButton(onClick = { vm.query = ""; vm.applyFeed(service, id) }) { Icon(Icons.Rounded.Clear, "Clear") } },
                        singleLine = true, shape = MaterialTheme.shapes.extraLarge,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { vm.applyFeed(service, id) }),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    )
                    vm.selectedTag?.let { t ->
                        FilterChip(selected = true, onClick = { vm.selectedTag = null; vm.applyFeed(service, id) }, label = { Text("tag: $t") }, trailingIcon = { Icon(Icons.Rounded.Clear, null, Modifier.size(16.dp)) }, modifier = Modifier.padding(bottom = 8.dp))
                    }
                }
            }
        }

        when (tabs[tab]) {
            "Posts" -> {
                if (vm.error != null && vm.posts.isEmpty() && !vm.loading) {
                    Column(Modifier.padding(pad).padding(12.dp)) { header(); ErrorView(vm.error!!, onRetry = { vm.applyFeed(service, id) }) }
                } else PostGrid(
                    posts = vm.posts, settings = settings, isLoadingMore = vm.loadingMore || vm.loading, endReached = vm.endReached,
                    onLoadMore = { vm.loadMore() }, state = gridState, header = header,
                    onOpen = { nav.navigate(Routes.post(it.service, it.user, it.id)) },
                    modifier = Modifier.padding(pad),
                )
                if (!vm.loading && vm.posts.isEmpty() && vm.error == null && vm.endReached) {
                    // Grid shows only the header; add an empty hint below it is handled by endReached text
                }
            }
            else -> Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
                header()
                when (tabs[tab]) {
                    "Tags" -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        vm.tags.forEach { t ->
                            AssistChip(onClick = { vm.selectedTag = t.tag; tab = 0; vm.applyFeed(service, id) }, label = { Text("${t.tag}  ·  ${t.postCount}") })
                        }
                    }
                    "Announcements" -> vm.announcements.forEach { a ->
                        Card(Modifier.fillMaxWidth().padding(vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            Column(Modifier.padding(14.dp)) {
                                Text(formatDate(a.published ?: a.added, withTime = true), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                HtmlContent(a.content ?: "", onLink = { openUrl(context, it, nav) })
                            }
                        }
                    }
                    "DMs" -> vm.dms.forEach { d ->
                        Card(Modifier.fillMaxWidth().padding(vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                            Column(Modifier.padding(14.dp)) {
                                Text("Added ${d.added}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(6.dp))
                                HtmlContent(d.contentHtml, onLink = { openUrl(context, it, nav) })
                            }
                        }
                    }
                    "Fancards" -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        vm.fancards.forEach { f ->
                            f.url?.let { u ->
                                AsyncImage(u, null, contentScale = ContentScale.Crop, modifier = Modifier.size(160.dp).clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainerHigh))
                            }
                        }
                    }
                    "Linked" -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        vm.links.forEach { c -> CreatorRow(c, onClick = { nav.navigate(Routes.creator(c.service, c.id)) }) }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        if (vm.loading && vm.posts.isEmpty() && tabs[tab] == "Posts" && vm.creator == null) {
            Box(Modifier.fillMaxSize().padding(pad)) { LoadingView() }
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleSmall)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
