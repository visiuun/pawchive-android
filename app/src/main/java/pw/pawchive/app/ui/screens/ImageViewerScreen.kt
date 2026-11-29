@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package pw.pawchive.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import pw.pawchive.app.Graph
import pw.pawchive.app.data.Downloader
import pw.pawchive.app.ui.components.LoadingView
import pw.pawchive.app.ui.shareText
import pw.pawchive.app.ui.vm.PostViewModel

@Composable
fun ImageViewerScreen(nav: NavHostController, service: String, user: String, id: String, startIndex: Int) {
    val vm: PostViewModel = viewModel(key = "post/$service/$user/$id")
    val context = LocalContext.current
    LaunchedEffect(Unit) { vm.load(service, user, id) }
    val post = vm.post
    var chrome by remember { mutableStateOf(true) }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (post == null) {
            LoadingView()
        } else {
            val images = post.images
            val pager = rememberPagerState(initialPage = startIndex.coerceIn(0, (images.size - 1).coerceAtLeast(0))) { images.size }
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
                val img = images[page]
                val zoomState = rememberZoomableImageState(rememberZoomableState())
                ZoomableAsyncImage(
                    model = img.fullUrl,
                    contentDescription = img.name,
                    state = zoomState,
                    onClick = { chrome = !chrome },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            AnimatedVisibility(chrome, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter)) {
                TopAppBar(
                    title = {
                        Text(
                            "${pager.currentPage + 1} / ${images.size}  ·  ${images.getOrNull(pager.currentPage)?.name ?: ""}",
                            maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall,
                        )
                    },
                    navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                    actions = {
                        val img = images.getOrNull(pager.currentPage)
                        IconButton(onClick = { img?.fullUrl?.let { shareText(context, it) } }) { Icon(Icons.Rounded.Share, "Share") }
                        IconButton(onClick = {
                            val f = img ?: return@IconButton
                            val artist = vm.creator?.name?.ifBlank { null } ?: user
                            Downloader.download(context, f, artist, Graph.cookieHeader())
                        }) { Icon(Icons.Rounded.Download, "Download") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Black.copy(alpha = 0.55f),
                        titleContentColor = Color.White, navigationIconContentColor = Color.White, actionIconContentColor = Color.White,
                    ),
                )
            }
            AnimatedVisibility(chrome, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
                Text(
                    post.displayTitle, color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.55f)).navigationBarsPadding().padding(16.dp),
                )
            }
        }
    }
}

