package pw.pawchive.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class LayoutMode { GRID, LIST }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val oled: Boolean = false,
    val dynamicColor: Boolean = true,
    val gridColumns: Int = 2,
    val layout: LayoutMode = LayoutMode.GRID,
    val blurThumbnails: Boolean = false,
    val showServiceBadge: Boolean = true,
    val hideTags: String = "",
    val onlyTags: String = "",
    val notifyNewPosts: Boolean = false,
    val notifyIntervalMinutes: Int = 60,
    val autoUpdate: Boolean = true,
)

class SettingsRepo(private val context: Context) {
    private object K {
        val theme = stringPreferencesKey("theme")
        val oled = booleanPreferencesKey("oled")
        val dynamic = booleanPreferencesKey("dynamic")
        val columns = intPreferencesKey("columns")
        val layout = stringPreferencesKey("layout")
        val blur = booleanPreferencesKey("blur")
        val badge = booleanPreferencesKey("badge")
        val hideTags = stringPreferencesKey("hide_tags")
        val onlyTags = stringPreferencesKey("only_tags")
        val notify = booleanPreferencesKey("notify_new_posts")
        val notifyInterval = intPreferencesKey("notify_interval")
        val autoUpdate = booleanPreferencesKey("auto_update")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeMode = p[K.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            oled = p[K.oled] ?: false,
            dynamicColor = p[K.dynamic] ?: true,
            gridColumns = p[K.columns] ?: 2,
            layout = p[K.layout]?.let { runCatching { LayoutMode.valueOf(it) }.getOrNull() } ?: LayoutMode.GRID,
            blurThumbnails = p[K.blur] ?: false,
            showServiceBadge = p[K.badge] ?: true,
            hideTags = p[K.hideTags] ?: "",
            onlyTags = p[K.onlyTags] ?: "",
            notifyNewPosts = p[K.notify] ?: false,
            notifyIntervalMinutes = p[K.notifyInterval] ?: 60,
            autoUpdate = p[K.autoUpdate] ?: true,
        )
    }

    suspend fun setTheme(m: ThemeMode) = context.dataStore.edit { it[K.theme] = m.name }
    suspend fun setOled(v: Boolean) = context.dataStore.edit { it[K.oled] = v }
    suspend fun setDynamic(v: Boolean) = context.dataStore.edit { it[K.dynamic] = v }
    suspend fun setColumns(v: Int) = context.dataStore.edit { it[K.columns] = v.coerceIn(1, 4) }
    suspend fun setLayout(m: LayoutMode) = context.dataStore.edit { it[K.layout] = m.name }
    suspend fun setBlur(v: Boolean) = context.dataStore.edit { it[K.blur] = v }
    suspend fun setBadge(v: Boolean) = context.dataStore.edit { it[K.badge] = v }
    suspend fun setHideTags(v: String) = context.dataStore.edit { it[K.hideTags] = v }
    suspend fun setOnlyTags(v: String) = context.dataStore.edit { it[K.onlyTags] = v }
    suspend fun setNotify(v: Boolean) = context.dataStore.edit { it[K.notify] = v }
    suspend fun setNotifyInterval(v: Int) = context.dataStore.edit { it[K.notifyInterval] = v }
    suspend fun setAutoUpdate(v: Boolean) = context.dataStore.edit { it[K.autoUpdate] = v }
}
