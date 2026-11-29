package pw.pawchive.app

import android.app.Application
import android.os.Build
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import coil3.video.VideoFrameDecoder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pw.pawchive.app.data.NewPostsWorker
import pw.pawchive.app.data.PawchiveApi
import pw.pawchive.app.data.PersistentCookieJar
import pw.pawchive.app.data.SessionState
import pw.pawchive.app.data.SettingsRepo

/** Tiny service locator; no DI framework needed for an app this size. */
object Graph {
    lateinit var api: PawchiveApi
    lateinit var settings: SettingsRepo
    lateinit var session: SessionState
    lateinit var cookieJar: PersistentCookieJar

    /** Cookie header for DownloadManager so logged-in-only files still work. */
    fun cookieHeader(): String? =
        cookieJar.loadForRequest(okhttp3.HttpUrl.Builder().scheme("https").host("pawchive.pw").build())
            .joinToString("; ") { "${it.name}=${it.value}" }.ifBlank { null }
}

class PawchiveApp : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        Graph.cookieJar = PersistentCookieJar(this)
        Graph.session = SessionState(this)
        Graph.api = PawchiveApi(this, Graph.cookieJar, Graph.session)
        Graph.settings = SettingsRepo(this)
        // Re-arm the background new-post check if the user enabled it.
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            val s = Graph.settings.settings.first()
            if (s.notifyNewPosts && Graph.session.isLoggedIn) NewPostsWorker.schedule(this@PawchiveApp, s.notifyIntervalMinutes)
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { Graph.api.client }))
                if (Build.VERSION.SDK_INT >= 28) add(AnimatedImageDecoder.Factory()) else add(GifDecoder.Factory())
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
            .diskCache { DiskCache.Builder().directory(cacheDir.resolve("images")).maxSizeBytes(512L * 1024 * 1024).build() }
            .crossfade(true)
            .build()
}
