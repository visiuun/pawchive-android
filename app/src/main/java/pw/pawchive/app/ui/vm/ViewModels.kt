package pw.pawchive.app.ui.vm

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pw.pawchive.app.Graph
import pw.pawchive.app.data.Announcement
import pw.pawchive.app.data.Comment
import pw.pawchive.app.data.Creator
import pw.pawchive.app.data.Dm
import pw.pawchive.app.data.Fancard
import pw.pawchive.app.data.HashResult
import pw.pawchive.app.data.PopularPage
import pw.pawchive.app.data.Post
import pw.pawchive.app.data.Tag

const val PAGE = 50
private const val MAX_FILTER_PAGES = 5

/** Process-wide creator name index, loaded lazily from the cached /creators list. */
object CreatorIndex {
    private val _names = MutableStateFlow<Map<String, String>>(emptyMap())
    val names: StateFlow<Map<String, String>> = _names
    private var loading = false

    fun ensureLoaded(scope: kotlinx.coroutines.CoroutineScope) {
        if (loading || _names.value.isNotEmpty()) return
        loading = true
        scope.launch(Dispatchers.IO) {
            try {
                val list = Graph.api.allCreators()
                _names.value = HashMap<String, String>(list.size * 2).apply {
                    list.forEach { put("${it.service}/${it.id}", it.name) }
                }
            } catch (_: Exception) {
            } finally { loading = false }
        }
    }

    fun remember(creator: Creator) {
        if (_names.value["${creator.service}/${creator.id}"] != creator.name) {
            _names.value = _names.value + ("${creator.service}/${creator.id}" to creator.name)
        }
    }
}

/** Generic offset-paged feed of posts. */
open class PostFeedViewModel : ViewModel() {
    var posts by mutableStateOf<List<Post>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var loadingMore by mutableStateOf(false); private set
    var refreshing by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var endReached by mutableStateOf(false); private set
    private var offset = 0
    private var job: Job? = null
    private var loader: (suspend (Int) -> List<Post>)? = null
    private var hideTags: Set<String> = emptySet()
    private var onlyTags: Set<String> = emptySet()

    /** Returns true when the filters actually changed (so callers can force a reload). */
    fun setTagFilters(hide: String, only: String): Boolean {
        val h = hide.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        val o = only.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        val changed = h != hideTags || o != onlyTags
        hideTags = h; onlyTags = o
        return changed
    }

    /**
     * Fetch pages from [from] until at least one post survives the tag filters, or the feed ends.
     * Without this a fully-filtered page left the grid empty and it never asked for more.
     */
    private suspend fun fetchFiltered(from: Int): Triple<List<Post>, Int, Boolean> {
        var off = from
        var acc = emptyList<Post>()
        repeat(MAX_FILTER_PAGES) {
            val page = loader!!.invoke(off)
            off += page.size
            acc = acc + filtered(page)
            val end = page.isEmpty() || page.size < PAGE
            if (end || acc.isNotEmpty()) return Triple(acc, off, end)
        }
        return Triple(acc, off, false)
    }

    private fun filtered(list: List<Post>): List<Post> {
        if (hideTags.isEmpty() && onlyTags.isEmpty()) return list
        return list.filter { p ->
            val tags = p.tags.map { it.lowercase() }
            (hideTags.isEmpty() || tags.none { it in hideTags }) && (onlyTags.isEmpty() || tags.any { it in onlyTags })
        }
    }

    fun start(force: Boolean = false, loader: suspend (Int) -> List<Post>) {
        if (this.loader != null && !force && posts.isNotEmpty()) return
        this.loader = loader
        reload()
    }

    fun reload() {
        job?.cancel()
        offset = 0
        endReached = false
        error = null
        loading = posts.isEmpty()
        refreshing = posts.isNotEmpty()
        job = viewModelScope.launch {
            try {
                val (list, off, end) = fetchFiltered(0)
                posts = list
                offset = off
                endReached = end
                CreatorIndex.ensureLoaded(viewModelScope)
            } catch (e: Exception) {
                error = e.message ?: "Error"
            } finally {
                loading = false; refreshing = false
            }
        }
    }

    fun loadMore() {
        if (loadingMore || endReached || loading) return
        loadingMore = true
        job = viewModelScope.launch {
            try {
                val (list, off, end) = fetchFiltered(offset)
                posts = posts + list
                offset = off
                endReached = end
            } catch (e: Exception) {
                error = e.message
            } finally { loadingMore = false }
        }
    }
}

class HomeViewModel : PostFeedViewModel()
class SearchViewModel : PostFeedViewModel() {
    var query by mutableStateOf("")
    var tag by mutableStateOf("")
    var started = false
}

class CreatorsViewModel : ViewModel() {
    var all by mutableStateOf<List<Creator>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var query by mutableStateOf("")
    var service by mutableStateOf<String?>(null)
    var sort by mutableStateOf(Sort.FAVORITES)
    var pageCount by mutableStateOf(100)

    enum class Sort(val label: String) { FAVORITES("Popular"), UPDATED("Recently updated"), INDEXED("Recently added"), NAME("Name") }

    fun load(force: Boolean = false) {
        if (loading || (all.isNotEmpty() && !force)) return
        loading = true; error = null
        viewModelScope.launch {
            try {
                all = Graph.api.allCreators(force)
                CreatorIndex.ensureLoaded(viewModelScope)
            } catch (e: Exception) { error = e.message ?: "Error" } finally { loading = false }
        }
    }

    suspend fun compute(): List<Creator> = withContext(Dispatchers.Default) {
        val q = query.trim().lowercase()
        var list = all.asSequence()
        service?.let { s -> list = list.filter { it.service == s } }
        if (q.isNotEmpty()) list = list.filter { it.name.lowercase().contains(q) || it.id == q || (it.publicId?.lowercase()?.contains(q) ?: false) }
        val sorted = when (sort) {
            Sort.FAVORITES -> list.sortedByDescending { it.favorited ?: 0 }
            Sort.UPDATED -> list.sortedByDescending { it.updated ?: "" }
            Sort.INDEXED -> list.sortedByDescending { it.indexed ?: "" }
            Sort.NAME -> list.sortedBy { it.name.lowercase() }
        }
        sorted.toList()
    }
}

class CreatorViewModel : PostFeedViewModel() {
    var creator by mutableStateOf<Creator?>(null); private set
    var tags by mutableStateOf<List<Tag>>(emptyList()); private set
    var links by mutableStateOf<List<Creator>>(emptyList()); private set
    var announcements by mutableStateOf<List<Announcement>>(emptyList()); private set
    var fancards by mutableStateOf<List<Fancard>>(emptyList()); private set
    var dms by mutableStateOf<List<Dm>>(emptyList()); private set
    var profileError by mutableStateOf<String?>(null); private set
    var isFavorite by mutableStateOf<Boolean?>(null); private set
    var favBusy by mutableStateOf(false); private set
    var query by mutableStateOf("")
    var selectedTag by mutableStateOf<String?>(null)
    private var loadedFor: String? = null

    fun load(service: String, id: String) {
        val key = "$service/$id"
        if (loadedFor == key) return
        loadedFor = key
        viewModelScope.launch {
            try {
                creator = Graph.api.creatorProfile(service, id).also { CreatorIndex.remember(it) }
            } catch (e: Exception) { profileError = e.message }
        }
        viewModelScope.launch { tags = Graph.api.creatorTags(service, id) }
        viewModelScope.launch { links = Graph.api.creatorLinks(service, id) }
        viewModelScope.launch { announcements = Graph.api.creatorAnnouncements(service, id) }
        viewModelScope.launch { if (service == "fanbox") fancards = Graph.api.creatorFancards(service, id) }
        viewModelScope.launch { dms = Graph.api.creatorDms(service, id) }
        viewModelScope.launch {
            if (Graph.session.isLoggedIn) {
                isFavorite = try { Graph.api.favoriteCreators().any { it.service == service && it.id == id } } catch (_: Exception) { null }
            }
        }
        applyFeed(service, id)
    }

    fun applyFeed(service: String, id: String) {
        val q = query; val t = selectedTag
        start(force = true) { off -> Graph.api.creatorPosts(service, id, off, q, t) }
    }

    fun toggleFavorite(service: String, id: String, onResult: (String) -> Unit) {
        if (favBusy) return
        favBusy = true
        viewModelScope.launch {
            try {
                val add = isFavorite != true
                if (Graph.api.favoriteCreator(service, id, add)) {
                    isFavorite = add
                    onResult(if (add) "Added to favorites" else "Removed from favorites")
                } else onResult("Could not update favorite")
            } catch (e: Exception) { onResult(e.message ?: "Error") } finally { favBusy = false }
        }
    }
}

class PostViewModel : ViewModel() {
    var post by mutableStateOf<Post?>(null); private set
    var creator by mutableStateOf<Creator?>(null); private set
    var comments by mutableStateOf<List<Comment>>(emptyList()); private set
    var revisions by mutableStateOf<List<Post>>(emptyList()); private set
    var loading by mutableStateOf(true); private set
    var error by mutableStateOf<String?>(null); private set
    var isFavorite by mutableStateOf<Boolean?>(null); private set
    var isFlagged by mutableStateOf<Boolean?>(null); private set
    var busy by mutableStateOf(false); private set
    private var loadedFor: String? = null

    fun load(service: String, user: String, id: String, force: Boolean = false) {
        val key = "$service/$user/$id"
        if (loadedFor == key && !force) return
        loadedFor = key
        loading = true; error = null
        viewModelScope.launch {
            try {
                post = Graph.api.post(service, user, id)
            } catch (e: Exception) { error = e.message ?: "Error" } finally { loading = false }
        }
        viewModelScope.launch {
            creator = CreatorIndex.names.value["$service/$user"]?.let { Creator(id = user, name = it, service = service) }
            try { creator = Graph.api.creatorProfile(service, user).also { CreatorIndex.remember(it) } } catch (_: Exception) {}
        }
        viewModelScope.launch { comments = try { Graph.api.comments(service, user, id) } catch (_: Exception) { emptyList() } }
        viewModelScope.launch { revisions = try { Graph.api.revisions(service, user, id) } catch (_: Exception) { emptyList() } }
        viewModelScope.launch { isFlagged = try { Graph.api.isFlagged(service, user, id) } catch (_: Exception) { null } }
        viewModelScope.launch {
            if (Graph.session.isLoggedIn) {
                isFavorite = try { Graph.api.favoritePosts().any { it.service == service && it.id == id } } catch (_: Exception) { null }
            }
        }
    }

    fun toggleFavorite(service: String, user: String, id: String, onResult: (String) -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                val add = isFavorite != true
                if (Graph.api.favoritePost(service, user, id, add)) {
                    isFavorite = add
                    onResult(if (add) "Post favorited" else "Removed from favorites")
                } else onResult("Could not update favorite")
            } catch (e: Exception) { onResult(e.message ?: "Error") } finally { busy = false }
        }
    }

    fun flag(service: String, user: String, id: String, onResult: (String) -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                if (Graph.api.flagPost(service, user, id)) { isFlagged = true; onResult("Post flagged for re-import") }
                else onResult("Could not flag post")
            } catch (e: Exception) { onResult(e.message ?: "Error") } finally { busy = false }
        }
    }
}

class FavoritesViewModel : ViewModel() {
    var posts by mutableStateOf<List<Post>>(emptyList()); private set
    var creators by mutableStateOf<List<Creator>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set

    fun load() {
        if (loading) return
        loading = true; error = null
        viewModelScope.launch {
            try {
                val p = Graph.api.favoritePosts()
                val c = Graph.api.favoriteCreators()
                posts = p.sortedByDescending { it.favedSeq ?: 0 }
                creators = c.sortedByDescending { it.updated ?: "" }
                c.forEach { CreatorIndex.remember(it) }
                CreatorIndex.ensureLoaded(viewModelScope)
            } catch (e: Exception) {
                error = e.message ?: "Error"
                if (e is pw.pawchive.app.data.ApiException && e.code == 401) Graph.session.setLoggedIn(null)
            } finally { loading = false }
        }
    }

    fun unfavoriteCreator(c: Creator) = viewModelScope.launch {
        try { if (Graph.api.favoriteCreator(c.service, c.id, false)) creators = creators - c } catch (_: Exception) {}
    }

    fun unfavoritePost(p: Post) = viewModelScope.launch {
        try { if (Graph.api.favoritePost(p.service, p.user, p.id, false)) posts = posts - p } catch (_: Exception) {}
    }
}

class PopularViewModel : ViewModel() {
    var page by mutableStateOf<PopularPage?>(null); private set
    var posts by mutableStateOf<List<Post>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var loadingMore by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var date by mutableStateOf<String?>(null); private set
    var period by mutableStateOf<String?>(null); private set
    private var offset = 0
    var endReached by mutableStateOf(false); private set

    fun load(date: String? = this.date, period: String? = this.period) {
        this.date = date; this.period = period
        loading = true; error = null; offset = 0; endReached = false
        viewModelScope.launch {
            try {
                val p = Graph.api.popular(date, period, 0)
                page = p; posts = p.posts
                offset = p.posts.size
                endReached = p.posts.size < PAGE
                CreatorIndex.ensureLoaded(viewModelScope)
            } catch (e: Exception) { error = e.message ?: "Error" } finally { loading = false }
        }
    }

    fun loadMore() {
        if (loadingMore || endReached || loading) return
        loadingMore = true
        viewModelScope.launch {
            try {
                val p = Graph.api.popular(date, period, offset)
                posts = posts + p.posts
                offset += p.posts.size
                endReached = p.posts.isEmpty()
            } catch (e: Exception) { error = e.message } finally { loadingMore = false }
        }
    }

    /** Navigate using an href from the page's prev/next links. */
    fun navigate(href: String?) {
        href ?: return
        val u = android.net.Uri.parse(href)
        load(u.getQueryParameter("date"), u.getQueryParameter("period"))
    }
}

class TagsViewModel : ViewModel() {
    var tags by mutableStateOf<List<Tag>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var query by mutableStateOf("")
    fun load() {
        if (loading || tags.isNotEmpty()) return
        loading = true; error = null
        viewModelScope.launch {
            try { tags = Graph.api.popularTags() } catch (e: Exception) { error = e.message ?: "Error" } finally { loading = false }
        }
    }
}

class DmsViewModel : ViewModel() {
    var dms by mutableStateOf<List<Dm>>(emptyList()); private set
    var loading by mutableStateOf(false); private set
    var loadingMore by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var endReached by mutableStateOf(false); private set
    private var offset = 0
    fun load() {
        if (loading || dms.isNotEmpty()) return
        loading = true; error = null
        viewModelScope.launch {
            try { val (l, _) = Graph.api.dms(0); dms = l; offset = l.size; endReached = l.size < PAGE }
            catch (e: Exception) { error = e.message ?: "Error" } finally { loading = false }
        }
    }
    fun loadMore() {
        if (loadingMore || endReached || loading) return
        loadingMore = true
        viewModelScope.launch {
            try { val (l, _) = Graph.api.dms(offset); dms = dms + l; offset += l.size; endReached = l.isEmpty() }
            catch (e: Exception) { error = e.message } finally { loadingMore = false }
        }
    }
}

class HashViewModel : ViewModel() {
    var result by mutableStateOf<HashResult?>(null); private set
    var searched by mutableStateOf(false); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    fun search(hash: String) {
        loading = true; error = null; searched = true
        viewModelScope.launch {
            try { result = Graph.api.searchHash(hash) } catch (e: Exception) { error = e.message ?: "Error" } finally { loading = false }
        }
    }
}

class LoginViewModel : ViewModel() {
    var username by mutableStateOf("")
    var password by mutableStateOf("")
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    fun login(onSuccess: () -> Unit) {
        if (loading) return
        loading = true; error = null
        viewModelScope.launch {
            val r = Graph.api.login(username.trim(), password)
            loading = false
            r.onSuccess { onSuccess() }.onFailure { error = it.message ?: "Login failed" }
        }
    }
}

class ExploreViewModel : ViewModel() {
    var busy by mutableStateOf(false); private set
    var version by mutableStateOf<String?>(null); private set
    fun randomPost(onResult: (Triple<String, String, String>?) -> Unit, onError: (String) -> Unit) {
        busy = true
        viewModelScope.launch {
            try { onResult(Graph.api.randomPost()) } catch (e: Exception) { onError(e.message ?: "Error") } finally { busy = false }
        }
    }
    fun randomCreator(onResult: (Pair<String, String>) -> Unit, onError: (String) -> Unit) {
        busy = true
        viewModelScope.launch {
            try { onResult(Graph.api.randomCreator()) } catch (e: Exception) { onError(e.message ?: "Error") } finally { busy = false }
        }
    }
    fun loadVersion() = viewModelScope.launch { version = try { Graph.api.appVersion() } catch (_: Exception) { null } }
}
