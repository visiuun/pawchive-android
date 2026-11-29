@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package pw.pawchive.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import pw.pawchive.app.data.Creator
import pw.pawchive.app.data.SERVICES
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.components.tabBottomPadding
import pw.pawchive.app.ui.components.CreatorRow
import pw.pawchive.app.ui.components.EmptyView
import pw.pawchive.app.ui.components.ErrorView
import pw.pawchive.app.ui.components.LoadingView
import pw.pawchive.app.ui.vm.CreatorsViewModel

@Composable
fun CreatorsScreen(nav: NavHostController) {
    val vm: CreatorsViewModel = viewModel()
    LaunchedEffect(Unit) { vm.load() }
    var results by remember { mutableStateOf<List<Creator>>(emptyList()) }
    LaunchedEffect(vm.all, vm.query, vm.service, vm.sort) {
        if (vm.query.isNotEmpty()) delay(150)
        results = vm.compute()
        vm.pageCount = 100
    }
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text("Creators") },
                scrollBehavior = scroll,
                actions = { IconButton(onClick = { vm.load(force = true) }) { Icon(Icons.Rounded.Refresh, "Refresh index") } },
            )
        },
    ) { pad ->
        Column(Modifier.padding(top = pad.calculateTopPadding()).fillMaxSize()) {
            OutlinedTextField(
                value = vm.query, onValueChange = { vm.query = it },
                placeholder = { Text("Search ${vm.all.size.takeIf { it > 0 }?.let { "%,d".format(it) } ?: ""} creators") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = { if (vm.query.isNotEmpty()) IconButton(onClick = { vm.query = "" }) { Icon(Icons.Rounded.Clear, "Clear") } },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = vm.service == null, onClick = { vm.service = null }, label = { Text("All") })
                SERVICES.forEach { s -> FilterChip(selected = vm.service == s.id, onClick = { vm.service = if (vm.service == s.id) null else s.id }, label = { Text(s.label) }) }
            }
            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CreatorsViewModel.Sort.entries.forEach { s -> FilterChip(selected = vm.sort == s, onClick = { vm.sort = s }, label = { Text(s.label) }) }
            }
            Spacer(Modifier.height(4.dp))
            when {
                vm.loading && vm.all.isEmpty() -> LoadingView(label = "Downloading creator index (~15 MB, cached for 12 h)…")
                vm.error != null && vm.all.isEmpty() -> ErrorView(vm.error!!, onRetry = { vm.load(force = true) })
                results.isEmpty() -> EmptyView("No creators match")
                else -> {
                    val shown = results.take(vm.pageCount)
                    LazyColumn(contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 8.dp + tabBottomPadding()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(shown, key = { it.service + "/" + it.id }) { c ->
                            CreatorRow(c, onClick = { nav.navigate(Routes.creator(c.service, c.id)) })
                        }
                        if (shown.size < results.size) item {
                            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.Center) {
                                TextButton(onClick = { vm.pageCount += 100 }) { Text("Show more (${"%,d".format(results.size - shown.size)} left)") }
                            }
                            LaunchedEffect(shown.size) { vm.pageCount += 100 }
                        }
                        item { Spacer(Modifier.width(1.dp)) }
                    }
                }
            }
        }
    }
}
