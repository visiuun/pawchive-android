@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package pw.pawchive.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import pw.pawchive.app.Graph
import pw.pawchive.app.data.AppSettings
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.components.EmptyView
import pw.pawchive.app.ui.components.ErrorView
import pw.pawchive.app.ui.components.LoadingView
import pw.pawchive.app.ui.components.PostGrid
import pw.pawchive.app.ui.vm.CreatorIndex
import pw.pawchive.app.ui.vm.SearchViewModel

@Composable
fun SearchScreen(nav: NavHostController, settings: AppSettings, initialQuery: String, initialTag: String) {
    val vm: SearchViewModel = viewModel()
    val names by CreatorIndex.names.collectAsState()
    val kb = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }

    fun run() {
        kb?.hide()
        vm.setTagFilters(settings.hideTags, settings.onlyTags)
        val q = vm.query; val t = vm.tag
        vm.start(force = true) { off -> Graph.api.recentPosts(off, q, t) }
    }

    LaunchedEffect(Unit) {
        if (!vm.started) {
            vm.started = true
            vm.query = initialQuery; vm.tag = initialTag
            if (initialQuery.isNotBlank() || initialTag.isNotBlank()) run() else focus.requestFocus()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                title = {
                    OutlinedTextField(
                        value = vm.query, onValueChange = { vm.query = it },
                        placeholder = { Text("Search posts") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.extraLarge,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { run() }),
                        trailingIcon = {
                            if (vm.query.isNotEmpty()) IconButton(onClick = { vm.query = "" }) { Icon(Icons.Rounded.Clear, "Clear") }
                        },
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                },
                actions = { IconButton(onClick = { run() }) { Icon(Icons.Rounded.Search, "Search") } },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (vm.tag.isNotBlank()) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    InputChip(selected = true, onClick = { vm.tag = ""; run() }, label = { Text("tag: ${vm.tag}") }, trailingIcon = { Icon(Icons.Rounded.Clear, null) })
                    Spacer(Modifier.width(8.dp))
                }
            }
            when {
                vm.loading -> LoadingView(label = "Searching…")
                vm.error != null && vm.posts.isEmpty() -> ErrorView(vm.error!!, onRetry = { run() })
                vm.posts.isEmpty() && (vm.query.isNotBlank() || vm.tag.isNotBlank()) && !vm.loading && vm.endReached -> EmptyView("No posts found")
                vm.posts.isEmpty() -> EmptyView("Search titles, content and file names across the archive", icon = Icons.Rounded.Search)
                else -> PostGrid(
                    posts = vm.posts, settings = settings, isLoadingMore = vm.loadingMore, endReached = vm.endReached,
                    onLoadMore = { vm.loadMore() }, creatorNames = names,
                    onOpen = { nav.navigate(Routes.post(it.service, it.user, it.id)) },
                )
            }
        }
    }
}
