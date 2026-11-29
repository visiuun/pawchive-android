@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package pw.pawchive.app.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import pw.pawchive.app.Graph
import pw.pawchive.app.data.AppSettings
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.components.ErrorView
import pw.pawchive.app.ui.components.LoadingView
import pw.pawchive.app.ui.components.PostGrid
import pw.pawchive.app.ui.vm.CreatorIndex
import pw.pawchive.app.ui.vm.HomeViewModel

@Composable
fun HomeScreen(nav: NavHostController, settings: AppSettings) {
    val vm: HomeViewModel = viewModel()
    val names by CreatorIndex.names.collectAsState()
    val user by Graph.session.username.collectAsState()
    LaunchedEffect(settings.hideTags, settings.onlyTags) {
        val changed = vm.setTagFilters(settings.hideTags, settings.onlyTags)
        vm.start(force = changed && vm.posts.isNotEmpty()) { off -> Graph.api.recentPosts(off) }
    }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Pawchive") },
                subtitle = { Text(if (user != null) "Recent posts · signed in as $user" else "Recent posts") },
                scrollBehavior = scroll,
                actions = {
                    IconButton(onClick = { nav.navigate(Routes.search()) }) { Icon(Icons.Default.Search, "Search") }
                    IconButton(onClick = { nav.navigate(if (user != null) Routes.FAVORITES else Routes.LOGIN) }) { Icon(Icons.Outlined.AccountCircle, "Account") }
                    IconButton(onClick = { nav.navigate(Routes.SETTINGS) }) { Icon(Icons.Outlined.Settings, "Settings") }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer),
            )
        },
    ) { pad ->
        PullToRefreshBox(isRefreshing = vm.refreshing, onRefresh = { vm.reload() }, modifier = Modifier.padding(pad).fillMaxSize()) {
            when {
                vm.loading -> LoadingView(label = "Fetching recent posts…")
                vm.error != null && vm.posts.isEmpty() -> ErrorView(vm.error!!, onRetry = { vm.reload() })
                else -> PostGrid(
                    posts = vm.posts, settings = settings, isLoadingMore = vm.loadingMore, endReached = vm.endReached,
                    onLoadMore = { vm.loadMore() }, creatorNames = names,
                    onOpen = { nav.navigate(Routes.post(it.service, it.user, it.id)) },
                )
            }
        }
    }
}
