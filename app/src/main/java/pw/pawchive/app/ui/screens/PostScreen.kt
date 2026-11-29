@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package pw.pawchive.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import kotlinx.coroutines.launch
import pw.pawchive.app.Graph
import pw.pawchive.app.data.BASE_URL
import pw.pawchive.app.data.Comment
import pw.pawchive.app.data.Downloader
import pw.pawchive.app.data.PawFile
import pw.pawchive.app.data.Post
import pw.pawchive.app.data.formatDate
import pw.pawchive.app.ui.Routes
import pw.pawchive.app.ui.components.CreatorAvatar
import pw.pawchive.app.ui.components.ErrorView
import pw.pawchive.app.ui.components.ExpressiveMenu
import pw.pawchive.app.ui.components.MenuEntry
import pw.pawchive.app.ui.components.HtmlContent
import pw.pawchive.app.ui.components.LoadingView
import pw.pawchive.app.ui.components.ServiceBadge
import pw.pawchive.app.ui.copyText
import pw.pawchive.app.ui.openUrl
import pw.pawchive.app.ui.shareText
import pw.pawchive.app.ui.vm.PostViewModel

@Composable
fun PostScreen(nav: NavHostController, service: String, user: String, id: String) {
    val vm: PostViewModel = viewModel(key = "post/$service/$user/$id")
    val context = LocalContext.current
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val loggedIn by Graph.session.username.collectAsState()
    var menu by remember { mutableStateOf(false) }
    var confirmFlag by remember { mutableStateOf(false) }
    var showRevisions by remember { mutableStateOf(false) }
    LaunchedEffect(service, user, id) { vm.load(service, user, id) }
    val scroll = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val post = vm.post
    val artist = vm.creator?.name?.ifBlank { null } ?: user
    val webUrl = "$BASE_URL/$service/user/$user/post/$id"

    fun toast(m: String) = scope.launch { snack.showSnackbar(m) }
    fun downloadFile(f: PawFile) {
        Downloader.download(context, f, artist, Graph.cookieHeader())
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            TopAppBar(
                title = { Text(post?.displayTitle ?: "Post", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                scrollBehavior = scroll,
                actions = {
                    if (post != null) {
                        IconButton(onClick = {
                            if (loggedIn == null) nav.navigate(Routes.LOGIN) else vm.toggleFavorite(service, user, id) { toast(it) }
                        }) {
                            Icon(if (vm.isFavorite == true) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Favorite", tint = if (vm.isFavorite == true) MaterialTheme.colorScheme.primary else androidx.compose.material3.LocalContentColor.current)
                        }
                        IconButton(onClick = { shareText(context, webUrl) }) { Icon(Icons.Rounded.Share, "Share") }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "More") }
                            ExpressiveMenu(
                                expanded = menu, onDismiss = { menu = false },
                                entries = listOfNotNull(
                                    MenuEntry("Open on website", Icons.AutoMirrored.Rounded.OpenInNew) { openUrl(context, webUrl) },
                                    MenuEntry("Copy link", Icons.Rounded.Link) { copyText(context, webUrl) },
                                    if (vm.revisions.isNotEmpty()) MenuEntry("Revisions (${vm.revisions.size})", Icons.Rounded.History) { showRevisions = true } else null,
                                    MenuEntry(
                                        if (vm.isFlagged == true) "Already flagged for re-import" else "Flag for re-import",
                                        if (vm.isFlagged == true) Icons.Rounded.Flag else Icons.Outlined.Flag,
                                        enabled = vm.isFlagged != true,
                                    ) { confirmFlag = true },
                                ),
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            val downloadable = post?.downloadable.orEmpty()
            if (downloadable.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = {
                        val n = Downloader.downloadAll(context, downloadable, artist, Graph.cookieHeader())
                        if (n > 0) toast("Queued $n download${if (n == 1) "" else "s"}")
                    },
                    icon = { Icon(Icons.Rounded.Download, null) },
                    text = { Text("Download all (${downloadable.size})") },
                )
            }
        },
    ) { pad ->
        when {
            vm.loading && post == null -> LoadingView(Modifier.padding(pad))
            post == null -> ErrorView(vm.error ?: "Post not found", Modifier.padding(pad), onRetry = { vm.load(service, user, id, force = true) })
            else -> PostBody(nav, post, vm, artist, pad, ::downloadFile)
        }
    }

    if (confirmFlag) {
        AlertDialog(
            onDismissRequest = { confirmFlag = false },
            title = { Text("Flag post for re-import?") },
            text = { Text("Use this if the post is broken, missing files, or outdated. The importer will re-fetch it on the next run.") },
            confirmButton = { TextButton(onClick = { confirmFlag = false; vm.flag(service, user, id) { toast(it) } }) { Text("Flag") } },
            dismissButton = { TextButton(onClick = { confirmFlag = false }) { Text("Cancel") } },
        )
    }
    if (showRevisions) {
        AlertDialog(
            onDismissRequest = { showRevisions = false },
            title = { Text("Revisions") },
            text = {
                Column {
                    vm.revisions.forEach { r ->
                        Text("• #${r.revisionId}  ${formatDate(r.edited ?: r.added, withTime = true)}  ·  ${r.allFiles.size} files", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRevisions = false }) { Text("Close") } },
        )
    }
}

@Composable
private fun PostBody(nav: NavHostController, post: Post, vm: PostViewModel, artist: String, pad: androidx.compose.foundation.layout.PaddingValues, download: (PawFile) -> Unit) {
    val context = LocalContext.current
    val images = post.images
    val videos = post.videos
    val others = post.others
    fun play(f: PawFile) {
        val url = f.streamUrl
        if (url != null) nav.navigate(Routes.video(url, f.name ?: "Video"))
        else f.downloadUrl?.let { openUrl(context, it) }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(top = pad.calculateTopPadding(), bottom = pad.calculateBottomPadding() + 88.dp)) {
        // Creator header
        item {
            Row(
                Modifier.fillMaxWidth().clickable { nav.navigate(Routes.creator(post.service, post.user)) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val c = vm.creator ?: pw.pawchive.app.data.Creator(id = post.user, name = artist, service = post.service)
                CreatorAvatar(c, 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(artist, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ServiceBadge(post.service)
                        Spacer(Modifier.width(8.dp))
                        Text(formatDate(post.published, withTime = true), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Text(post.displayTitle, style = MaterialTheme.typography.headlineSmall)
                if (post.tags.isNotEmpty()) {
                    FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        post.tags.forEach { t -> AssistChip(onClick = { nav.navigate(Routes.search(tag = t)) }, label = { Text(t) }) }
                    }
                }
                if (post.edited != null && post.edited != post.published) {
                    Text("Edited ${formatDate(post.edited, withTime = true)} · Added ${formatDate(post.added)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
        // Content
        if (!post.content.isNullOrBlank()) item {
            HtmlContent(
                post.content, Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                onLink = { openUrl(context, it, nav) },
                onImage = { url -> openUrl(context, url) },
            )
        }
        post.embedUrl?.let { url ->
            item {
                Card(onClick = { openUrl(context, url) }, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    Column(Modifier.padding(14.dp)) {
                        Text(post.embedSubject ?: "Embedded link", style = MaterialTheme.typography.titleSmall)
                        post.embedDescription?.let { Text(it, style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis) }
                        Text(url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        // Videos
        if (videos.isNotEmpty()) {
            item { SectionLabel("Videos (${videos.size})") }
            itemsIndexed(videos) { _, v ->
                Card(
                    onClick = { play(v) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)) {
                        // Use the post's image thumbnail as a poster. Never hand the video URL itself to Coil:
                        // its video-frame decoder would download the entire file just to draw one frame.
                        post.thumbUrl?.let { AsyncImage(it, null, contentScale = ContentScale.Crop, alpha = 0.6f, modifier = Modifier.fillMaxSize()) }
                        Surface(Modifier.align(Alignment.Center).size(64.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                    FileRow(v, onDownload = { download(v) }, onOpen = { play(v) })
                }
            }
        }
        // Images
        if (images.isNotEmpty()) {
            item { SectionLabel("Images (${images.size})") }
            itemsIndexed(images) { i, img ->
                Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    // Full-size originals can be several MB; show the small thumbnail until the original arrives
                    // (and keep it if the original fails).
                    val thumb: @Composable () -> Unit = {
                        img.thumbUrl?.let { AsyncImage(it, img.name, contentScale = ContentScale.FillWidth, modifier = Modifier.fillMaxWidth()) }
                            ?: Box(Modifier.fillMaxWidth().aspectRatio(1f))
                    }
                    SubcomposeAsyncImage(
                        model = img.fullUrl, contentDescription = img.name, contentScale = ContentScale.FillWidth,
                        loading = { thumb() },
                        error = { thumb() },
                        modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { nav.navigate(Routes.viewer(post.service, post.user, post.id, i)) },
                    )
                    FileRow(img, onDownload = { download(img) }, onOpen = { nav.navigate(Routes.viewer(post.service, post.user, post.id, i)) })
                }
            }
        }
        // Other attachments
        if (others.isNotEmpty()) {
            item { SectionLabel("Attachments (${others.size})") }
            itemsIndexed(others) { _, f ->
                Surface(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
                    FileRow(f, onDownload = { download(f) }, onOpen = { if (f.canPlay) play(f) else f.downloadUrl?.let { openUrl(context, it) } }, showIcon = true)
                }
            }
        }
        if (post.allFiles.isEmpty()) item {
            Text("This post has no files.", Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Prev / next
        item {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                FilledTonalButton(onClick = { post.next?.let { nav.navigate(Routes.post(post.service, post.user, it)) } }, enabled = post.next != null) {
                    Icon(Icons.Rounded.ChevronLeft, null); Text("Older")
                }
                FilledTonalButton(onClick = { post.prev?.let { nav.navigate(Routes.post(post.service, post.user, it)) } }, enabled = post.prev != null) {
                    Text("Newer"); Icon(Icons.Rounded.ChevronRight, null)
                }
            }
        }
        // Comments
        if (vm.comments.isNotEmpty()) {
            item { HorizontalDivider(Modifier.padding(horizontal = 16.dp)); SectionLabel("Comments (${vm.comments.size})") }
            itemsIndexed(vm.comments) { _, c -> CommentRow(c, nested = c.parentId != null) }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, Modifier.padding(horizontal = 16.dp, vertical = 10.dp), style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun FileRow(f: PawFile, onDownload: () -> Unit, onOpen: () -> Unit, showIcon: Boolean = false) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (showIcon) {
            Icon(if (f.isAudio) Icons.Rounded.Audiotrack else Icons.AutoMirrored.Rounded.InsertDriveFile, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(f.name ?: "file", style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val sub = buildString {
                append(f.extension.uppercase().ifBlank { "FILE" })
                if (f.deferred == true) append(" · streamed")
                f.tempExpires?.let { append(" · link expires ${formatDate(it)}") }
            }
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (f.downloadUrl != null) FilledTonalIconButton(onClick = onDownload) { Icon(Icons.Rounded.Download, "Download") }
    }
}

@Composable
private fun CommentRow(c: Comment, nested: Boolean) {
    val context = LocalContext.current
    Column(Modifier.padding(start = if (nested) 40.dp else 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(c.commenterName ?: c.commenter ?: "Anonymous", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.width(8.dp))
            Text(formatDate(c.published, withTime = true), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HtmlContent(c.content ?: "", onLink = { openUrl(context, it) })
    }
}

