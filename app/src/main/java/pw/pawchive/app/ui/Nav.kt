package pw.pawchive.app.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import pw.pawchive.app.data.AppSettings
import pw.pawchive.app.ui.screens.CreatorScreen
import pw.pawchive.app.ui.screens.CreatorsScreen
import pw.pawchive.app.ui.screens.DmsScreen
import pw.pawchive.app.ui.screens.ExploreScreen
import pw.pawchive.app.ui.screens.FavoritesScreen
import pw.pawchive.app.ui.screens.HashScreen
import pw.pawchive.app.ui.screens.HomeScreen
import pw.pawchive.app.ui.screens.ImageViewerScreen
import pw.pawchive.app.ui.screens.LoginScreen
import pw.pawchive.app.ui.screens.PopularScreen
import pw.pawchive.app.ui.screens.PostScreen
import pw.pawchive.app.ui.screens.SearchScreen
import pw.pawchive.app.ui.screens.SettingsScreen
import pw.pawchive.app.ui.screens.TagsScreen
import pw.pawchive.app.ui.screens.VideoScreen

object Routes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val CREATORS = "creators"
    const val FAVORITES = "favorites"
    const val SETTINGS = "settings"
    const val LOGIN = "login"
    const val POPULAR = "popular"
    const val TAGS = "tags"
    const val DMS = "dms"
    const val HASH = "hash"

    /**
     * Encode a value for a route query argument. Navigation already percent-decodes arguments
     * (Uri.decode) before handing them to the destination, so [dec] must not decode again:
     * doing so turned "+" into spaces and broke URLs containing "%xx" sequences.
     */
    fun enc(s: String): String = android.net.Uri.encode(s)
    fun dec(s: String?): String = s ?: ""

    fun search(q: String = "", tag: String = "") = "search?q=${enc(q)}&tag=${enc(tag)}"
    fun creator(service: String, id: String) = "creator/$service/$id"
    fun post(service: String, user: String, id: String) = "post/$service/$user/$id"
    fun viewer(service: String, user: String, id: String, index: Int) = "viewer/$service/$user/$id?index=$index"
    fun video(url: String, title: String) = "video?url=${enc(url)}&title=${enc(title)}"

    /** Map a pawchive.pw web URL to an in-app route (deep links / share handling). */
    fun fromWebUrl(url: String): String? {
        val u = runCatching { android.net.Uri.parse(url) }.getOrNull() ?: return null
        val segs = u.pathSegments
        return when {
            segs.size >= 5 && segs[1] == "user" && segs[3] == "post" -> post(segs[0], segs[2], segs[4])
            segs.size >= 3 && segs[1] == "user" -> creator(segs[0], segs[2])
            segs.firstOrNull() == "posts" && segs.getOrNull(1) == "popular" -> POPULAR
            segs.firstOrNull() == "posts" && segs.getOrNull(1) == "tags" -> TAGS
            segs.firstOrNull() == "posts" -> search(u.getQueryParameter("q") ?: "", u.getQueryParameter("tag") ?: "")
            segs.firstOrNull() == "artists" -> CREATORS
            segs.firstOrNull() == "dms" -> DMS
            segs.firstOrNull() == "favorites" -> FAVORITES
            segs.firstOrNull() == "search_hash" -> HASH
            else -> null
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Outlined.Home, Icons.Filled.Home),
    Tab(Routes.EXPLORE, "Explore", Icons.Outlined.Explore, Icons.Filled.Explore),
    Tab(Routes.CREATORS, "Creators", Icons.Outlined.People, Icons.Filled.People),
    Tab(Routes.FAVORITES, "Favorites", Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite),
)

@Composable
fun PawNavHost(nav: NavHostController, settings: AppSettings) {
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBar = tabs.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBar) {
                NavigationBar {
                    tabs.forEach { t ->
                        val selected = currentRoute == t.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                nav.navigate(t.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(if (selected) t.selectedIcon else t.icon, t.label) },
                            label = { Text(t.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(bottom = if (showBar) padding.calculateBottomPadding() else 0.dp),
            enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 12 } },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(160)) + slideOutHorizontally(tween(260)) { it / 12 } },
        ) {
            composable(Routes.HOME) { HomeScreen(nav, settings) }
            composable(Routes.EXPLORE) { ExploreScreen(nav) }
            composable(Routes.CREATORS) { CreatorsScreen(nav) }
            composable(Routes.FAVORITES) { FavoritesScreen(nav, settings) }
            composable(Routes.SETTINGS) { SettingsScreen(nav, settings) }
            composable(Routes.LOGIN) { LoginScreen(nav) }
            composable(Routes.POPULAR) { PopularScreen(nav, settings) }
            composable(Routes.TAGS) { TagsScreen(nav) }
            composable(Routes.DMS) { DmsScreen(nav) }
            composable(Routes.HASH) { HashScreen(nav, settings) }
            composable(
                "search?q={q}&tag={tag}",
                arguments = listOf(
                    navArgument("q") { type = NavType.StringType; defaultValue = "" },
                    navArgument("tag") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { e ->
                SearchScreen(nav, settings, Routes.dec(e.arguments?.getString("q")), Routes.dec(e.arguments?.getString("tag")))
            }
            composable("creator/{service}/{id}") { e ->
                CreatorScreen(nav, settings, e.arguments?.getString("service") ?: "", e.arguments?.getString("id") ?: "")
            }
            composable("post/{service}/{user}/{id}") { e ->
                PostScreen(
                    nav,
                    e.arguments?.getString("service") ?: "",
                    e.arguments?.getString("user") ?: "",
                    e.arguments?.getString("id") ?: "",
                )
            }
            composable(
                "viewer/{service}/{user}/{id}?index={index}",
                arguments = listOf(navArgument("index") { type = NavType.IntType; defaultValue = 0 }),
            ) { e ->
                ImageViewerScreen(
                    nav,
                    e.arguments?.getString("service") ?: "",
                    e.arguments?.getString("user") ?: "",
                    e.arguments?.getString("id") ?: "",
                    e.arguments?.getInt("index") ?: 0,
                )
            }
            composable(
                "video?url={url}&title={title}",
                arguments = listOf(
                    navArgument("url") { type = NavType.StringType; defaultValue = "" },
                    navArgument("title") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { e ->
                VideoScreen(nav, Routes.dec(e.arguments?.getString("url")), Routes.dec(e.arguments?.getString("title")))
            }
        }
    }
}

