@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package pw.pawchive.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import pw.pawchive.app.data.NewPostsWorker
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Login
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pw.pawchive.app.Graph
import pw.pawchive.app.data.AppSettings
import pw.pawchive.app.data.BASE_URL
import pw.pawchive.app.data.LayoutMode
import pw.pawchive.app.data.ThemeMode
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.components.SectionHeader
import pw.pawchive.app.ui.openUrl

@Composable
fun SettingsScreen(nav: NavHostController, s: AppSettings) {
    val scope = rememberCoroutineScope()
    val repo = Graph.settings
    val user by Graph.session.username.collectAsState()
    val context = LocalContext.current
    var hide by remember(s.hideTags) { mutableStateOf(s.hideTags) }
    var only by remember(s.onlyTags) { mutableStateOf(s.onlyTags) }
    LaunchedEffect(hide) { delay(500); if (hide != s.hideTags) repo.setHideTags(hide) }
    LaunchedEffect(only) { delay(500); if (only != s.onlyTags) repo.setOnlyTags(only) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            SectionHeader("Account")
            if (user != null) {
                ListItem(
                    headlineContent = { Text("Signed in as $user") },
                    supportingContent = { Text("Favorites sync with your Pawchive account") },
                    trailingContent = {
                        OutlinedButton(onClick = { scope.launch { Graph.api.logout() } }) { Icon(Icons.AutoMirrored.Filled.Logout, null); Spacer(Modifier.width(6.dp)); Text("Log out") }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                )
                ListItem(headlineContent = { Text("Manage account & keys") }, supportingContent = { Text("Opens pawchive.pw in the browser") }, modifier = Modifier.clickableItem { openUrl(context, "$BASE_URL/account/keys") })
                ListItem(headlineContent = { Text("Review DMs") }, modifier = Modifier.clickableItem { openUrl(context, "$BASE_URL/account/review_dms") })
            } else {
                Button(onClick = { nav.navigate(Routes.LOGIN) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Login, null); Spacer(Modifier.width(8.dp)); Text("Log in")
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionHeader("Appearance")
            Text("Theme", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween), modifier = Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEachIndexed { i, m ->
                    ToggleButton(
                        checked = s.themeMode == m,
                        onCheckedChange = { scope.launch { repo.setTheme(m) } },
                        shapes = when (i) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            ThemeMode.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(m.name.lowercase().replaceFirstChar { it.uppercase() }) }
                }
            }
            SwitchRow("OLED true black", "Pure black backgrounds in dark mode", s.oled) { scope.launch { repo.setOled(it) } }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SwitchRow("Dynamic color", "Use your wallpaper's Material You palette", s.dynamicColor) { scope.launch { repo.setDynamic(it) } }
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionHeader("Feed")
            Text("Layout", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween), modifier = Modifier.fillMaxWidth()) {
                ToggleButton(checked = s.layout == LayoutMode.GRID, onCheckedChange = { scope.launch { repo.setLayout(LayoutMode.GRID) } }, shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(), modifier = Modifier.weight(1f)) { Text("Grid") }
                ToggleButton(checked = s.layout == LayoutMode.LIST, onCheckedChange = { scope.launch { repo.setLayout(LayoutMode.LIST) } }, shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(), modifier = Modifier.weight(1f)) { Text("List") }
            }
            if (s.layout == LayoutMode.GRID) {
                Text("Grid columns: ${s.gridColumns}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
                Slider(value = s.gridColumns.toFloat(), onValueChange = { scope.launch { repo.setColumns(it.toInt()) } }, valueRange = 1f..4f, steps = 2)
            }
            SwitchRow("Blur thumbnails", "Blur previews in feeds until you open a post", s.blurThumbnails) { scope.launch { repo.setBlur(it) } }
            SwitchRow("Show service badge", "Patreon / Fanbox / Discord labels on cards", s.showServiceBadge) { scope.launch { repo.setBadge(it) } }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionHeader("Tag filters")
            Text("Applied to feeds and search. Comma-separated.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(value = hide, onValueChange = { hide = it }, label = { Text("Hide posts with tags") }, placeholder = { Text("e.g. wip, poll") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            OutlinedTextField(value = only, onValueChange = { only = it }, label = { Text("Only show posts with tags") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionHeader("Notifications")
            val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                if (granted) { scope.launch { repo.setNotify(true) }; NewPostsWorker.schedule(context, s.notifyIntervalMinutes) }
            }
            fun enableNotify(on: Boolean) {
                if (!on) { scope.launch { repo.setNotify(false) }; NewPostsWorker.cancel(context); return }
                if (Build.VERSION.SDK_INT >= 33 && !NewPostsWorker.canNotify(context)) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else { scope.launch { repo.setNotify(true) }; NewPostsWorker.schedule(context, s.notifyIntervalMinutes) }
            }
            if (user == null) {
                Text("Log in to get notified about new posts from your favorite creators.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                SwitchRow("New posts from favorites", "Check favorited creators in the background and notify on new posts", s.notifyNewPosts) { enableNotify(it) }
                if (s.notifyNewPosts) {
                    Text("Check every", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp))
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15 to "15 min", 30 to "30 min", 60 to "1 h", 180 to "3 h", 360 to "6 h", 1440 to "Daily").forEach { (m, label) ->
                            FilterChip(selected = s.notifyIntervalMinutes == m, onClick = { scope.launch { repo.setNotifyInterval(m) }; NewPostsWorker.schedule(context, m) }, label = { Text(label) })
                        }
                    }
                    TextButton(onClick = { NewPostsWorker.checkNow(context) }) { Text("Check now") }
                    Text("Android may delay background checks to save battery. Taps open the post in the app.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionHeader("Downloads")
            Text(
                "Files are saved to Downloads/Pawchive as\n[artist] - filename_pawchive.ext\nusing the system download manager.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SectionHeader("About")
            ListItem(headlineContent = { Text("Pawchive for Android 1.0.0") }, supportingContent = { Text("Unofficial open-source client. Material 3 Expressive.") })
            ListItem(headlineContent = { Text("Website") }, supportingContent = { Text(BASE_URL) }, modifier = Modifier.clickableItem { openUrl(context, BASE_URL) })
            ListItem(headlineContent = { Text("API documentation") }, modifier = Modifier.clickableItem { openUrl(context, "$BASE_URL/api/schema") })
            ListItem(headlineContent = { Text("Telegram community") }, modifier = Modifier.clickableItem { openUrl(context, "https://t.me/pawchivest") })
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onChange) },
        modifier = Modifier.clickableItem { onChange(!checked) },
    )
}

private fun Modifier.clickableItem(onClick: () -> Unit): Modifier = this.clickable(onClick = onClick)
