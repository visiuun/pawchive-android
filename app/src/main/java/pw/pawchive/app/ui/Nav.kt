package pw.pawchive.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import pw.pawchive.app.data.AppSettings
import pw.pawchive.app.ui.components.LocalBottomInset
import pw.pawchive.app.ui.components.PillNav
import pw.pawchive.app.ui.components.PillNavHeight
import pw.pawchive.app.ui.components.PillNavItem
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

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Rounded.Home),
    Tab(Routes.EXPLORE, "Explore", Icons.Rounded.Explore),
    Tab(Routes.CREATORS, "Creators", Icons.Rounded.People),
    Tab(Routes.FAVORITES, "Favorites", Icons.Rounded.Favorite),
    Tab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings),
)

/** Root of the app: the nav host with the floating M3 Expressive pill over the tab screens. */
@Composable
fun PawNavHost(nav: NavHostController, settings: AppSettings) {
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBar = tabs.any { it.route == currentRoute }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomInset = if (showBar) PillNavHeight + 28.dp + navBottom else navBottom
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val scale = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalBottomInset provides bottomInset) {
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize(),
            enterTransition = { slideInHorizontally(spatial) { it / 3 } + fadeIn(effects) },
            exitTransition = { scaleOut(scale, targetScale = 0.94f) + fadeOut(effects) },
            popEnterTransition = { scaleIn(scale, initialScale = 0.94f) + fadeIn(effects) },
            popExitTransition = { slideOutHorizontally(spatial) { it / 3 } + fadeOut(effects) },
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
            AnimatedVisibility(
                visible = showBar,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp),
                enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it * 2 } + fadeIn(),
                exit = slideOutVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it * 2 } + fadeOut(),
            ) {
                PillNav(
                    tabs.map { t ->
                        PillNavItem(t.label, t.icon, currentRoute == t.route) {
                            nav.navigate(t.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            }
        }
    }
}
