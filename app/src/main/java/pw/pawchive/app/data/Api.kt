package pw.pawchive.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class ApiException(val code: Int, message: String) : IOException(message)

class PawchiveApi(context: Context, val cookieJar: PersistentCookieJar, val session: SessionState) {

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val cacheDir = File(context.cacheDir, "api")

    /** Shared client: follows redirects, carries the session cookie, 60s timeouts, browser-ish UA. */
    val client: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", "Pawchive-Android/1.0 (okhttp)")
                .header("Accept", "application/json, text/html;q=0.9, */*;q=0.8")
                .build()
            chain.proceed(req)
        }
        .build()

    /** Client that does NOT follow redirects, used for login detection and random endpoints. */
    private val noRedirect: OkHttpClient = client.newBuilder().followRedirects(false).followSslRedirects(false).build()

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    private suspend fun getString(url: String): String = withContext(Dispatchers.IO) {
        client.newCall(Request.Builder().url(url).build()).execute().use { r ->
            val body = r.body?.string() ?: ""
            if (!r.isSuccessful) throw ApiException(r.code, errorMessage(r.code, body))
            body
        }
    }

    private fun errorMessage(code: Int, body: String): String {
        val fromJson = try { json.parseToJsonElement(body).let { (it as? kotlinx.serialization.json.JsonObject)?.get("error")?.toString()?.trim('"') } } catch (_: Exception) { null }
        return when {
            fromJson != null -> fromJson
            code == 401 -> "Login required"
            code == 404 -> "Not found"
            code == 429 -> "Rate limited, try again shortly"
            code in 500..599 -> "Server error ($code)"
            else -> "HTTP $code"
        }
    }

    private suspend inline fun <reified T> getJson(url: String): T =
        json.decodeFromString(getString(url))

    // ---------- Posts ----------

    suspend fun recentPosts(offset: Int = 0, query: String? = null, tag: String? = null): List<Post> {
        val sb = StringBuilder("$BASE_URL/api/v1/posts?o=$offset")
        if (!query.isNullOrBlank()) sb.append("&q=").append(enc(query))
        if (!tag.isNullOrBlank()) sb.append("&tag=").append(enc(tag))
        return getJson(sb.toString())
    }

    suspend fun creatorPosts(service: String, id: String, offset: Int = 0, query: String? = null, tag: String? = null): List<Post> {
        val sb = StringBuilder("$BASE_URL/api/v1/$service/user/$id?o=$offset")
        if (!query.isNullOrBlank()) sb.append("&q=").append(enc(query))
        if (!tag.isNullOrBlank()) sb.append("&tag=").append(enc(tag))
        return getJson(sb.toString())
    }

    suspend fun post(service: String, user: String, id: String): Post =
        getJson("$BASE_URL/api/v1/$service/user/$user/post/$id")

    suspend fun comments(service: String, user: String, id: String): List<Comment> =
        try { getJson("$BASE_URL/api/v1/$service/user/$user/post/$id/comments") } catch (e: ApiException) { if (e.code == 404) emptyList() else throw e }

    suspend fun revisions(service: String, user: String, id: String): List<Post> =
        try { getJson("$BASE_URL/api/v1/$service/user/$user/post/$id/revisions") } catch (e: ApiException) { if (e.code == 404) emptyList() else throw e }

    suspend fun isFlagged(service: String, user: String, id: String): Boolean = withContext(Dispatchers.IO) {
        client.newCall(Request.Builder().url("$BASE_URL/api/v1/$service/user/$user/post/$id/flag").build()).execute().use { it.code == 200 }
    }

    suspend fun flagPost(service: String, user: String, id: String): Boolean = withContext(Dispatchers.IO) {
        val req = Request.Builder().url("$BASE_URL/api/v1/$service/user/$user/post/$id/flag")
            .post(ByteArray(0).toRequestBody(null)).build()
        client.newCall(req).execute().use { it.code in 200..299 }
    }

    // ---------- Creators ----------

    suspend fun creatorProfile(service: String, id: String): Creator =
        getJson("$BASE_URL/api/v1/$service/user/$id/profile")

    suspend fun creatorTags(service: String, id: String): List<Tag> =
        try { getJson("$BASE_URL/api/v1/$service/user/$id/tags") } catch (e: ApiException) { emptyList() }

    suspend fun creatorLinks(service: String, id: String): List<Creator> =
        try { getJson("$BASE_URL/api/v1/$service/user/$id/links") } catch (e: ApiException) { emptyList() }

    suspend fun creatorAnnouncements(service: String, id: String): List<Announcement> =
        try { getJson("$BASE_URL/api/v1/$service/user/$id/announcements") } catch (e: ApiException) { emptyList() }

    suspend fun creatorFancards(service: String, id: String): List<Fancard> =
        try { getJson("$BASE_URL/api/v1/$service/user/$id/fancards") } catch (e: ApiException) { emptyList() }

    /**
     * Full creator index (~15 MB). Cached on disk for 12 hours; parsed once per process.
     */
    @Volatile private var creatorsCache: List<Creator>? = null

    suspend fun allCreators(force: Boolean = false): List<Creator> {
        creatorsCache?.takeIf { !force }?.let { return it }
        return withContext(Dispatchers.IO) {
            cacheDir.mkdirs()
            val f = File(cacheDir, "creators.json")
            val fresh = f.exists() && System.currentTimeMillis() - f.lastModified() < 12 * 3600_000L
            val text = if (fresh && !force) f.readText() else {
                val t = getString("$BASE_URL/api/v1/creators")
                f.writeText(t)
                t
            }
            val list = json.decodeFromString(ListSerializer(Creator.serializer()), text)
            creatorsCache = list
            list
        }
    }

    // ---------- Account ----------

    /**
     * Logs in through the website form. Success = redirect away from the login page.
     * Failure = 302 back to /account/login with a flash message in the session cookie.
     */
    suspend fun login(username: String, password: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val body = FormBody.Builder()
                .add("username", username)
                .add("password", password)
                .add("location", "/")
                .build()
            val req = Request.Builder().url("$BASE_URL/account/login").post(body).build()
            noRedirect.newCall(req).execute().use { r ->
                val loc = r.header("Location") ?: ""
                val ok = r.code in 300..399 && !loc.contains("/account/login")
                if (ok || (r.code == 200 && cookieJar.hasSession() && verifyLogin())) {
                    session.setLoggedIn(username)
                    Result.success(Unit)
                } else {
                    val msg = flashMessage() ?: "Username or password is incorrect"
                    Result.failure(ApiException(r.code, msg))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Decode Flask session cookie payload to pull out the flash message. */
    private fun flashMessage(): String? = try {
        val c = cookieJar.loadForRequest("$BASE_URL/".toHttpUrl()).firstOrNull { it.name == "session" } ?: return null
        val payload = c.value.substringBefore('.')
        val padded = payload + "=".repeat((4 - payload.length % 4) % 4)
        val decoded = String(android.util.Base64.decode(padded, android.util.Base64.URL_SAFE))
        Regex("\"message\",\\s*\"([^\"]+)\"").find(decoded)?.groupValues?.get(1)
    } catch (_: Exception) { null }

    suspend fun verifyLogin(): Boolean = withContext(Dispatchers.IO) {
        try {
            client.newCall(Request.Builder().url("$BASE_URL/api/v1/account/favorites?type=artist").build()).execute().use { it.code == 200 }
        } catch (_: Exception) { false }
    }

    suspend fun register(username: String, password: String, confirm: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val body = FormBody.Builder()
                .add("username", username)
                .add("password", password)
                .add("confirm_password", confirm)
                .add("favorites", "")
                .add("location", "/")
                .build()
            val req = Request.Builder().url("$BASE_URL/account/register").post(body).build()
            noRedirect.newCall(req).execute().use { r ->
                val loc = r.header("Location") ?: ""
                if (r.code in 300..399 && !loc.contains("/account/register")) {
                    session.setLoggedIn(username)
                    Result.success(Unit)
                } else {
                    val html = r.body?.string() ?: ""
                    val msg = flashMessage() ?: Jsoup.parse(html).select(".flash, .error, .form__error").text().ifBlank { null } ?: "Registration failed"
                    Result.failure(ApiException(r.code, msg))
                }
            }
        } catch (e: Exception) { Result.failure(e) }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        try { noRedirect.newCall(Request.Builder().url("$BASE_URL/account/logout").build()).execute().close() } catch (_: Exception) {}
        cookieJar.clear()
        session.setLoggedIn(null)
    }

    suspend fun favoriteCreators(): List<Creator> = getJson("$BASE_URL/api/v1/account/favorites?type=artist")
    suspend fun favoritePosts(): List<Post> = getJson("$BASE_URL/api/v1/account/favorites?type=post")

    private suspend fun simpleCall(url: String, method: String): Boolean = withContext(Dispatchers.IO) {
        val b = Request.Builder().url(url)
        if (method == "POST") b.post(ByteArray(0).toRequestBody(null)) else b.delete()
        client.newCall(b.build()).execute().use { r ->
            if (r.code == 401) throw ApiException(401, "Login required")
            r.code in 200..299
        }
    }

    suspend fun favoritePost(service: String, user: String, id: String, add: Boolean) =
        simpleCall("$BASE_URL/api/v1/favorites/post/$service/$user/$id", if (add) "POST" else "DELETE")

    suspend fun favoriteCreator(service: String, id: String, add: Boolean) =
        simpleCall("$BASE_URL/api/v1/favorites/creator/$service/$id", if (add) "POST" else "DELETE")

    // ---------- Misc ----------

    suspend fun searchHash(hash: String): HashResult? = try {
        getJson<HashResult>("$BASE_URL/api/v1/search_hash/${hash.trim().lowercase()}")
    } catch (e: ApiException) { if (e.code == 404) null else throw e }

    suspend fun appVersion(): String = getString("$BASE_URL/api/v1/app_version").trim()

    // ---------- HTML-only pages ----------

    private suspend fun getDoc(url: String): Document = Jsoup.parse(getString(url), url)

    private fun parsePostCards(doc: Document): List<Post> =
        doc.select("article.post-card").mapNotNull { a ->
            val id = a.attr("data-id").ifBlank { return@mapNotNull null }
            val service = a.attr("data-service")
            val user = a.attr("data-user")
            val title = a.selectFirst(".post-card__header")?.text()?.trim()
            val img = a.selectFirst("img.post-card__image")?.attr("src")
            val time = a.selectFirst("time")?.attr("datetime")
            val path = img?.substringAfter("/thumbnail/data", "")?.ifBlank { null }
            val footer = a.selectFirst(".post-card__footer")?.text() ?: ""
            val attachments = Regex("(\\d+) attachments?").find(footer)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            Post(
                id = id, user = user, service = service, title = title,
                published = time?.replace(' ', 'T'),
                file = path?.let { PawFile(name = it.substringAfterLast('/'), path = it) },
                attachments = List((attachments - (if (path != null) 1 else 0)).coerceAtLeast(0)) { PawFile() },
                substring = Regex("(\\d+) favorites?").find(footer)?.value,
            )
        }

    suspend fun popular(date: String? = null, period: String? = null, offset: Int = 0): PopularPage {
        val sb = StringBuilder("$BASE_URL/posts/popular?o=$offset")
        if (date != null) sb.append("&date=").append(date)
        if (period != null) sb.append("&period=").append(period)
        val doc = getDoc(sb.toString())
        val posts = parsePostCards(doc)
        val heading = doc.selectFirst(".site-section__heading")?.text() ?: "Popular posts"
        val range = doc.selectFirst(".site-section__heading span")?.attr("title") ?: ""
        fun link(container: String, which: String): String? {
            val el = doc.selectFirst("#$container") ?: return null
            val anchors = el.select("a")
            val a = when (which) {
                "prev" -> anchors.firstOrNull { it.text().contains("prev") }
                "next" -> anchors.firstOrNull { it.text().contains("next") }
                else -> anchors.firstOrNull { !it.text().contains("prev") && !it.text().contains("next") }
            }
            return a?.attr("href")
        }
        val maxOffset = doc.select(".paginator a[href*='o=']").mapNotNull { Regex("o=(\\d+)").find(it.attr("href"))?.groupValues?.get(1)?.toIntOrNull() }.maxOrNull() ?: 0
        return PopularPage(
            posts, heading, range,
            link("daily", "prev"), link("daily", "next"), link("daily", "cur"),
            link("weekly", "prev"), link("weekly", "next"), link("weekly", "cur"),
            link("monthly", "prev"), link("monthly", "next"), link("monthly", "cur"),
            maxOffset,
        )
    }

    suspend fun popularTags(): List<Tag> {
        val doc = getDoc("$BASE_URL/posts/tags")
        return doc.select("#tag-container article a").mapNotNull { a ->
            val spans = a.select("span")
            val name = spans.getOrNull(0)?.text()?.trim() ?: return@mapNotNull null
            val count = spans.getOrNull(1)?.text()?.replace(",", "")?.trim()?.toIntOrNull() ?: 0
            Tag(name, count)
        }
    }

    suspend fun dms(offset: Int = 0): Pair<List<Dm>, Int> {
        val doc = getDoc("$BASE_URL/dms?o=$offset")
        val list = doc.select("article.dm-card").map { a ->
            val userLink = a.selectFirst(".dms__user-link")?.attr("href") ?: ""
            val parts = userLink.trim('/').split('/')
            Dm(
                user = a.selectFirst(".dm-card__user")?.text() ?: "",
                service = parts.getOrNull(0) ?: "",
                userId = parts.getOrNull(2) ?: "",
                contentHtml = a.selectFirst(".dm-card__content")?.html() ?: "",
                added = a.selectFirst(".dm-card__added")?.text()?.removePrefix("Added:")?.trim() ?: "",
            )
        }
        val max = doc.select("a[href*='/dms?o=']").mapNotNull { Regex("o=(\\d+)").find(it.attr("href"))?.groupValues?.get(1)?.toIntOrNull() }.maxOrNull() ?: 0
        return list to max
    }

    suspend fun creatorDms(service: String, id: String): List<Dm> = try {
        val doc = getDoc("$BASE_URL/$service/user/$id/dms")
        doc.select("article.dm-card").map { a ->
            Dm(
                user = a.selectFirst(".dm-card__user")?.text() ?: "",
                service = service, userId = id,
                contentHtml = a.selectFirst(".dm-card__content")?.html() ?: "",
                added = a.selectFirst(".dm-card__added")?.text()?.removePrefix("Added:")?.trim() ?: "",
            )
        }
    } catch (_: Exception) { emptyList() }

    /** Returns (service, user, postId) for a random post, following the site's redirect. */
    suspend fun randomPost(): Triple<String, String, String> = withContext(Dispatchers.IO) {
        noRedirect.newCall(Request.Builder().url("$BASE_URL/posts/random").build()).execute().use { r ->
            val loc = r.header("Location")
            val m = loc?.let { Regex("/([a-z]+)/user/([^/]+)/post/([^/?#]+)").find(it) }
            if (m != null) return@use Triple(m.groupValues[1], m.groupValues[2], m.groupValues[3])
        }
        // Fallback: pick a random recent post from a random offset.
        val posts = recentPosts(offset = (0..2000).random() / 50 * 50)
        val p = posts.randomOrNull() ?: throw ApiException(502, "Random post unavailable")
        Triple(p.service, p.user, p.id)
    }

    suspend fun randomCreator(): Pair<String, String> = withContext(Dispatchers.IO) {
        noRedirect.newCall(Request.Builder().url("$BASE_URL/artists/random").build()).execute().use { r ->
            val loc = r.header("Location")
            val m = loc?.let { Regex("/([a-z]+)/user/([^/?#]+)").find(it) }
            if (m != null) return@use m.groupValues[1] to m.groupValues[2]
        }
        val c = allCreators().randomOrNull() ?: throw ApiException(502, "Random creator unavailable")
        c.service to c.id
    }
}
