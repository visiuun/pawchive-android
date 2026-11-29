@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package pw.pawchive.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import pw.pawchive.app.Graph
import pw.pawchive.app.data.AppSettings
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.components.tabBottomPadding
import pw.pawchive.app.ui.components.CreatorRow
import pw.pawchive.app.ui.components.EmptyView
import pw.pawchive.app.ui.components.ErrorView
import pw.pawchive.app.ui.components.LoadingView
import pw.pawchive.app.ui.components.PostGrid
import pw.pawchive.app.ui.vm.CreatorIndex
import pw.pawchive.app.ui.vm.FavoritesViewModel

@Composable
fun FavoritesScreen(nav: NavHostController, settings: AppSettings) {
    val user by Graph.session.username.collectAsState()
    val vm: FavoritesViewModel = viewModel()
    val names by CreatorIndex.names.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    LaunchedEffect(user) { if (user != null) vm.load() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Favorites") },
                actions = {
                    if (user != null) IconButton(onClick = { vm.load() }) { Icon(Icons.Rounded.Refresh, "Refresh") }
                },
            )
        },
    ) { pad ->
        if (user == null) {
            Column(Modifier.padding(top = pad.calculateTopPadding(), bottom = tabBottomPadding()).fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Rounded.Favorite, null, Modifier.height(56.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text("Sign in to see your favorites", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text("Favorited creators and posts sync with your Pawchive account.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(20.dp))
                Button(onClick = { nav.navigate(Routes.LOGIN) }, shapes = ButtonDefaults.shapes()) {
                    Icon(Icons.Rounded.Login, null); Spacer(Modifier.height(0.dp)); Text("  Log in")
                }
            }
            return@Scaffold
        }
        Column(Modifier.padding(top = pad.calculateTopPadding()).fillMaxSize()) {
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Creators (${vm.creators.size})") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Posts (${vm.posts.size})") })
            }
            PullToRefreshBox(isRefreshing = vm.loading && (vm.posts.isNotEmpty() || vm.creators.isNotEmpty()), onRefresh = { vm.load() }) {
                when {
                    vm.loading && vm.posts.isEmpty() && vm.creators.isEmpty() -> LoadingView()
                    vm.error != null && vm.posts.isEmpty() && vm.creators.isEmpty() -> ErrorView(vm.error!!, onRetry = { vm.load() })
                    tab == 0 -> if (vm.creators.isEmpty()) EmptyView("No favorite creators yet") else
                        LazyColumn(contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + tabBottomPadding()), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                            items(vm.creators, key = { it.service + it.id }) { c ->
                                CreatorRow(c, onClick = { nav.navigate(Routes.creator(c.service, c.id)) }) {
                                    IconButton(onClick = { vm.unfavoriteCreator(c) }) { Icon(Icons.Rounded.Favorite, "Unfavorite", tint = MaterialTheme.colorScheme.primary) }
                                }
                            }
                        }
                    else -> if (vm.posts.isEmpty()) EmptyView("No favorite posts yet") else
                        PostGrid(
                            posts = vm.posts, settings = settings, isLoadingMore = false, endReached = true, onLoadMore = {},
                            creatorNames = names, onOpen = { nav.navigate(Routes.post(it.service, it.user, it.id)) },
                            contentPadding = PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 12.dp + tabBottomPadding()),
                        )
                }
            }
        }
    }
}
