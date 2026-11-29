@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package pw.pawchive.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import pw.pawchive.app.data.AppSettings
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.components.EmptyView
import pw.pawchive.app.ui.components.ErrorView
import pw.pawchive.app.ui.components.LoadingView
import pw.pawchive.app.ui.components.PostGrid
import pw.pawchive.app.ui.humanSize
import pw.pawchive.app.ui.vm.CreatorIndex
import pw.pawchive.app.ui.vm.HashViewModel

@Composable
fun HashScreen(nav: NavHostController, settings: AppSettings) {
    val vm: HashViewModel = viewModel()
    val names by CreatorIndex.names.collectAsState()
    var hash by remember { mutableStateOf("") }
    val valid = hash.trim().matches(Regex("[0-9a-fA-F]{64}"))

    Scaffold(
        topBar = { TopAppBar(title = { Text("Hash lookup") }, navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } }) },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            Column(Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = hash, onValueChange = { hash = it }, label = { Text("SHA-256 of the file") },
                    leadingIcon = { Icon(Icons.Rounded.Fingerprint, null) }, singleLine = true,
                    isError = hash.isNotBlank() && !valid,
                    supportingText = { if (hash.isNotBlank() && !valid) Text("Needs 64 hex characters") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { if (valid) vm.search(hash) }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.search(hash) }, enabled = valid && !vm.loading, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Search, null); Text("  Look up")
                }
            }
            val r = vm.result
            when {
                vm.loading -> LoadingView()
                vm.error != null -> ErrorView(vm.error!!, onRetry = { vm.search(hash) })
                !vm.searched -> EmptyView("Paste a file hash to find which posts contain it", icon = Icons.Rounded.Fingerprint)
                r == null -> EmptyView("No file with that hash in the archive")
                else -> {
                    Card(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("${r.mime ?: "file"} · ${humanSize(r.size)} · ${r.ext ?: ""}", style = MaterialTheme.typography.titleSmall)
                            Text("Found in ${r.posts.size} post${if (r.posts.size == 1) "" else "s"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    PostGrid(posts = r.posts, settings = settings, isLoadingMore = false, endReached = true, onLoadMore = {}, creatorNames = names,
                        onOpen = { nav.navigate(Routes.post(it.service, it.user, it.id)) })
                }
            }
        }
    }
}
