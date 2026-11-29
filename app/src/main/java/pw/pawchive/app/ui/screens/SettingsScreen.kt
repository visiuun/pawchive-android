@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package pw.pawchive.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Attachment
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import pw.pawchive.app.data.NewPostsWorker
import pw.pawchive.app.data.ThemeMode
import pw.pawchive.app.data.UpdateManager
import pw.pawchive.app.data.Updater
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.components.ConnectedChoice
import pw.pawchive.app.ui.components.SettingsAction
import pw.pawchive.app.ui.components.SettingsBlock
import pw.pawchive.app.ui.components.SettingsGroup
import pw.pawchive.app.ui.components.SettingsSwitch
import pw.pawchive.app.ui.components.SubScreen
import pw.pawchive.app.ui.openUrl

@Composable
fun SettingsScreen(nav: NavHostController, s: AppSettings) {
    val scope = rememberCoroutineScope()
    val repo = Graph.settings
    val user by Graph.session.username.collectAsState()
    val updates by UpdateManager.state.collectAsState()
    val context = LocalContext.current
    var hide by remember(s.hideTags) { mutableStateOf(s.hideTags) }
    var only by remember(s.onlyTags) { mutableStateOf(s.onlyTags) }
    LaunchedEffect(hide) { delay(500); if (hide != s.hideTags) repo.setHideTags(hide) }
    LaunchedEffect(only) { delay(500); if (only != s.onlyTags) repo.setOnlyTags(only) }
    val version = Updater.currentVersion

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) { scope.launch { repo.setNotify(true) }; NewPostsWorker.schedule(context, s.notifyIntervalMinutes) }
    }
    fun enableNotify(on: Boolean) {
        if (!on) { scope.launch { repo.setNotify(false) }; NewPostsWorker.cancel(context); return }
        if (Build.VERSION.SDK_INT >= 33 && !NewPostsWorker.canNotify(context)) permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else { scope.launch { repo.setNotify(true) }; NewPostsWorker.schedule(context, s.notifyIntervalMinutes) }
    }

    SubScreen("Settings", onBack = null) { m ->
        item {
            SettingsGroup("Account", m) {
                if (user != null) {
                    SettingsAction("Signed in as $user", "Favorites sync with your Pawchive account", Icons.Rounded.Person, MaterialShapes.Cookie9Sided, 0, 4, onClick = null)
                    SettingsAction("Manage account & keys", "Opens pawchive.pw in the browser", Icons.Rounded.Key, MaterialShapes.Gem, 1, 4) {
                        openUrl(context, "$BASE_URL/account/keys")
                    }
                    SettingsAction("Review DMs", null, Icons.Rounded.Forum, MaterialShapes.Cookie4Sided, 2, 4) {
                        openUrl(context, "$BASE_URL/account/review_dms")
                    }
                    SettingsAction("Log out", null, Icons.AutoMirrored.Rounded.Logout, MaterialShapes.Arch, 3, 4) {
                        scope.launch { Graph.api.logout() }
                    }
                } else {
                    SettingsAction("Log in", "Sync favorites and get new-post alerts", Icons.AutoMirrored.Rounded.Login, MaterialShapes.Cookie9Sided, 0, 1, chevron = true) {
                        nav.navigate(Routes.LOGIN)
                    }
                }
            }
        }
        item {
            val dynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            val n = if (dynamic) 3 else 2
            SettingsGroup("Look & feel", m) {
                SettingsBlock("Theme", null, Icons.Rounded.Palette, MaterialShapes.Sunny, 0, n) {
                    ConnectedChoice(ThemeMode.entries, s.themeMode, { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } }, { scope.launch { repo.setTheme(it) } }, Modifier.fillMaxWidth())
                }
                if (dynamic) {
                    SettingsSwitch("Dynamic color", "Use your wallpaper's Material You palette", Icons.Rounded.ColorLens, MaterialShapes.Clover4Leaf, 1, n, s.dynamicColor) {
                        scope.launch { repo.setDynamic(it) }
                    }
                }
                SettingsSwitch("OLED black", "Pure black backgrounds in dark mode", Icons.Rounded.DarkMode, MaterialShapes.Cookie12Sided, n - 1, n, s.oled) {
                    scope.launch { repo.setOled(it) }
                }
            }
        }
        item {
            SettingsGroup("Feed", m) {
                SettingsBlock("Layout", null, Icons.Rounded.Dashboard, MaterialShapes.Square, 0, 4) {
                    ConnectedChoice(LayoutMode.entries, s.layout, { if (it == LayoutMode.GRID) "Grid" else "List" }, { scope.launch { repo.setLayout(it) } }, Modifier.fillMaxWidth())
                    if (s.layout == LayoutMode.GRID) {
                        Spacer(Modifier.height(10.dp))
                        ConnectedChoice((1..4).toList(), s.gridColumns, { "$it col" }, { scope.launch { repo.setColumns(it) } }, Modifier.fillMaxWidth())
                    }
                }
                SettingsSwitch("Blur thumbnails", "Blur previews in feeds until you open a post", Icons.Rounded.BlurOn, MaterialShapes.Cookie7Sided, 1, 4, s.blurThumbnails) {
                    scope.launch { repo.setBlur(it) }
                }
                SettingsSwitch("Service badges", "Patreon / Fanbox / Discord labels on cards", Icons.Rounded.Sell, MaterialShapes.Cookie6Sided, 2, 4, s.showServiceBadge) {
                    scope.launch { repo.setBadge(it) }
                }
                SettingsBlock("Tag filters", "Applied to feeds and search. Comma-separated.", Icons.Rounded.FilterAlt, MaterialShapes.Flower, 3, 4) {
                    OutlinedTextField(value = hide, onValueChange = { hide = it }, label = { Text("Hide posts with tags") }, placeholder = { Text("e.g. wip, poll") }, singleLine = true, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = only, onValueChange = { only = it }, label = { Text("Only show posts with tags") }, singleLine = true, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        item {
            SettingsGroup("Notifications", m) {
                if (user == null) {
                    SettingsAction("New posts from favorites", "Log in to get notified about new posts from your favorite creators", Icons.Rounded.Notifications, MaterialShapes.Cookie9Sided, 0, 1, onClick = null)
                } else {
                    val n = if (s.notifyNewPosts) 3 else 1
                    SettingsSwitch("New posts from favorites", "Checks favorited creators in the background", Icons.Rounded.Notifications, MaterialShapes.Cookie9Sided, 0, n, s.notifyNewPosts) { enableNotify(it) }
                    if (s.notifyNewPosts) {
                        SettingsBlock("Check every", "Android may delay background checks to save battery", Icons.Rounded.Schedule, MaterialShapes.Clover4Leaf, 1, n) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15 to "15 min", 30 to "30 min", 60 to "1 h", 180 to "3 h", 360 to "6 h", 1440 to "Daily").forEach { (mins, label) ->
                                    FilterChip(
                                        selected = s.notifyIntervalMinutes == mins,
                                        onClick = { scope.launch { repo.setNotifyInterval(mins) }; NewPostsWorker.schedule(context, mins) },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }
                        SettingsAction("Check now", null, Icons.Rounded.Refresh, MaterialShapes.Gem, 2, n) { NewPostsWorker.checkNow(context) }
                    }
                }
            }
        }
        item {
            SettingsGroup("Downloads", m) {
                SettingsAction(
                    "Saved to Downloads/Pawchive", "[artist] - filename_pawchive.ext, via the system download manager",
                    Icons.Rounded.Download, MaterialShapes.Arch, 0, 1, onClick = null,
                )
            }
        }
        if (UpdateManager.supported) item {
            SettingsGroup("Updates", m) {
                SettingsSwitch(
                    "Check for updates automatically", "Looks for new releases on GitHub when the app starts",
                    Icons.Rounded.Update, MaterialShapes.Cookie9Sided, 0, 2, s.autoUpdate,
                ) { scope.launch { repo.setAutoUpdate(it) } }
                val r = updates.release
                val progress = updates.progress
                val status = when {
                    progress != null -> "Downloading ${(progress * 100).toInt()}%"
                    updates.checking -> "Checking…"
                    updates.message != null -> updates.message
                    else -> "Installed version ${Updater.currentVersion}"
                }
                SettingsAction(
                    if (r != null) "Install version ${r.version}" else "Check for updates", status,
                    Icons.Rounded.SystemUpdate, MaterialShapes.Flower, 1, 2,
                ) { if (r != null) UpdateManager.install(context) else UpdateManager.check(context) }
            }
        }
        item {
            SettingsGroup("About", m) {
                SettingsAction("Pawchive for Android $version", "Unofficial client · Material 3 Expressive", Icons.Rounded.Info, MaterialShapes.Circle, 0, 5, onClick = null)
                SettingsAction("Website", BASE_URL.removePrefix("https://"), Icons.Rounded.Language, MaterialShapes.Flower, 1, 5) { openUrl(context, BASE_URL) }
                SettingsAction("API documentation", null, Icons.Rounded.Attachment, MaterialShapes.Cookie6Sided, 2, 5) { openUrl(context, "$BASE_URL/api/schema") }
                SettingsAction("Telegram community", null, Icons.Rounded.Send, MaterialShapes.Sunny, 3, 5) { openUrl(context, "https://t.me/pawchivest") }
                SettingsAction("Source code", Updater.REPO_URL.removePrefix("https://"), Icons.Rounded.Code, MaterialShapes.Gem, 4, 5) { openUrl(context, Updater.REPO_URL) }
            }
        }
        item {
            Text(
                "Font: Google Sans Flex, SIL Open Font License 1.1",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = m,
            )
        }
    }
}
