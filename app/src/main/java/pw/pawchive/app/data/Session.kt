package pw.pawchive.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Persistent cookie jar backed by SharedPreferences. Only pawchive.pw cookies are stored. */
class PersistentCookieJar(context: Context) : CookieJar {
    private val prefs: SharedPreferences = context.getSharedPreferences("cookies", Context.MODE_PRIVATE)
    private val store = HashMap<String, Cookie>()

    init {
        prefs.all.forEach { (k, v) ->
            (v as? String)?.let { raw ->
                val parts = raw.split("\n")
                if (parts.size >= 2) {
                    val url = "https://${parts[0]}/".toHttpUrlOrNull() ?: return@let
                    Cookie.parse(url, parts[1])?.let { c -> store[k] = c }
                }
            }
        }
    }

    @Synchronized
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val editor = prefs.edit()
        cookies.forEach { c ->
            val key = c.domain + "|" + c.name
            if (c.expiresAt < System.currentTimeMillis()) {
                store.remove(key); editor.remove(key)
            } else {
                store[key] = c
                editor.putString(key, c.domain + "\n" + c.toString())
            }
        }
        editor.apply()
    }

    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> =
        store.values.filter { it.matches(url) && it.expiresAt >= System.currentTimeMillis() }

    @Synchronized
    fun clear() {
        store.clear()
        prefs.edit().clear().apply()
    }

    @Synchronized
    fun hasSession(): Boolean = store.values.any { it.name == "session" }
}

/** Tracks login state across the app. */
class SessionState(context: Context) {
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)
    private val _username = MutableStateFlow(prefs.getString("username", null))
    val username: StateFlow<String?> = _username
    val isLoggedIn: Boolean get() = _username.value != null

    fun setLoggedIn(name: String?) {
        _username.value = name
        prefs.edit().putString("username", name).apply()
    }
}
