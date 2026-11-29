package pw.pawchive.app.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

const val BASE_URL = "https://pawchive.pw"
const val IMG_URL = "https://img.pawchive.pw"

/** Accepts either a numeric epoch (seconds) or an ISO string and yields an ISO-ish string. */
object FlexTimeSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("FlexTime", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): String? {
        val el = (decoder as JsonDecoder).decodeJsonElement()
        if (el is JsonNull) return null
        val p = el as? JsonPrimitive ?: return null
        p.longOrNull?.let { epoch ->
            return LocalDateTime.ofInstant(Instant.ofEpochSecond(epoch), ZoneOffset.UTC).toString()
        }
        return p.contentOrNull
    }
    override fun serialize(encoder: Encoder, value: String?) = encoder.encodeString(value ?: "")
}

/** Tags come as "{a,b,c}" (Postgres array text), a JSON array, or null. */
object TagsSerializer : KSerializer<List<String>> {
    override val descriptor: SerialDescriptor = ListSerializer(String.serializer()).descriptor
    override fun deserialize(decoder: Decoder): List<String> {
        val el = (decoder as JsonDecoder).decodeJsonElement()
        return when (el) {
            is JsonArray -> el.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
            is JsonPrimitive -> parsePgArray(el.contentOrNull)
            else -> emptyList()
        }
    }
    override fun serialize(encoder: Encoder, value: List<String>) =
        encoder.encodeSerializableValue(ListSerializer(String.serializer()), value)

    fun parsePgArray(s: String?): List<String> {
        if (s.isNullOrBlank()) return emptyList()
        var t = s.trim()
        if (t.startsWith("{")) t = t.substring(1)
        if (t.endsWith("}")) t = t.dropLast(1)
        if (t.isBlank()) return emptyList()
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQ = false
        var i = 0
        while (i < t.length) {
            val c = t[i]
            when {
                c == '"' -> inQ = !inQ
                c == '\\' && i + 1 < t.length -> { sb.append(t[i + 1]); i++ }
                c == ',' && !inQ -> { out += sb.toString(); sb.clear() }
                else -> sb.append(c)
            }
            i++
        }
        if (sb.isNotEmpty()) out += sb.toString()
        return out.map { it.trim() }.filter { it.isNotEmpty() }
    }
}

/**
 * A post file as returned by the API. Observed shapes:
 *  - stored:        {name, path, server: "https://nN.pawchive.pw"}  -> "$server/data$path?f=name"
 *  - preview only:  {name, path, preview_only}                       -> only a thumbnail exists
 *  - deferred:      {name, deferred, temp_url, temp_download_url?}   -> signed temp links (single-post endpoint only)
 *      temp_url is an HLS playlist ("/v/.../master.m3u8") for videos, or a direct file ("/f/...") otherwise.
 */
@Serializable
data class PawFile(
    val name: String? = null,
    val path: String? = null,
    val server: String? = null,
    /** Legacy numeric storage node; only used when [server] is absent. */
    val node: Int? = null,
    @SerialName("preview_only") val previewOnly: Boolean? = null,
    val deferred: Boolean? = null,
    @SerialName("temp_url") val tempUrl: String? = null,
    @SerialName("temp_download_url") val tempDownloadUrl: String? = null,
    @SerialName("temp_expires") val tempExpires: String? = null,
) {
    val extension: String
        get() = (name?.takeIf { '.' in it } ?: path ?: "").substringAfterLast('.', "").substringBefore('?').lowercase()
    val isImage: Boolean get() = extension in IMAGE_EXT
    val isHls: Boolean get() = tempUrl?.substringBefore('?')?.endsWith(".m3u8", ignoreCase = true) == true
    val isVideo: Boolean get() = isHls || extension in VIDEO_EXT
    val isAudio: Boolean get() = !isHls && extension in AUDIO_EXT
    val isEmpty: Boolean get() = path.isNullOrBlank() && tempUrl.isNullOrBlank() && tempDownloadUrl.isNullOrBlank()

    /** The original file on its storage server, if it has one. */
    private val storageUrl: String?
        get() {
            val p = path?.takeIf { it.isNotBlank() } ?: return null
            val host = server?.trimEnd('/')?.takeIf { it.isNotBlank() } ?: node?.let { "https://n$it.pawchive.pw" } ?: return null
            val fname = name?.takeIf { it.isNotBlank() }?.let { "?f=" + java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") } ?: ""
            return "$host/data$p$fname"
        }

    /** URL that downloads the original file, or null when no downloadable copy exists. */
    val downloadUrl: String?
        get() = tempDownloadUrl
            ?: tempUrl?.takeIf { !isHls }
            ?: storageUrl
            // Preview-only images still have a (reduced) copy on the thumbnail host; other types 404 there.
            ?: thumbUrl?.takeIf { isImage }

    /** Best URL for displaying the file in-app (full-size where possible). */
    val fullUrl: String? get() = downloadUrl

    /** URL for in-app playback: HLS playlist for deferred videos, otherwise the original file. */
    val streamUrl: String?
        get() = when {
            isHls -> tempUrl
            isVideo || isAudio -> tempUrl ?: storageUrl ?: tempDownloadUrl
            else -> null
        }

    val canPlay: Boolean get() = (isVideo || isAudio) && streamUrl != null

    val thumbUrl: String?
        get() {
            val p = path?.takeIf { it.isNotBlank() } ?: return null
            return "$IMG_URL/thumbnail/data${thumbPath(p)}"
        }

    companion object {
        private val IMAGE_EXT = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "avif", "jfif")
        private val VIDEO_EXT = setOf("mp4", "webm", "mov", "m4v", "mkv", "avi", "3gp", "ts")
        private val AUDIO_EXT = setOf("mp3", "wav", "ogg", "oga", "opus", "m4a", "flac", "aac")

        /** Stored paths look like "/2cb/b0/<hash>"; the leading digit is a storage flag the thumbnail host doesn't use. */
        internal fun thumbPath(p: String): String {
            val segs = p.trimStart('/').split('/')
            if (segs.size >= 3 && segs[0].length == 3 && segs[1].length == 2 && segs[2].startsWith(segs[0].substring(1))) {
                return "/" + (listOf(segs[0].substring(1)) + segs.drop(1)).joinToString("/")
            }
            return p
        }
    }
}

@Serializable
data class Post(
    val id: String,
    val user: String,
    val service: String,
    val title: String? = null,
    val substring: String? = null,
    val content: String? = null,
    val embed: JsonElement? = null,
    @SerialName("shared_file") val sharedFile: Boolean? = null,
    val added: String? = null,
    val published: String? = null,
    val edited: String? = null,
    val file: PawFile? = null,
    val attachments: List<PawFile> = emptyList(),
    val poll: JsonElement? = null,
    val captions: JsonElement? = null,
    @Serializable(with = TagsSerializer::class) val tags: List<String> = emptyList(),
    val origin: String? = null,
    @SerialName("preview_state") val previewState: String? = null,
    @SerialName("has_full") val hasFull: Boolean? = null,
    val next: String? = null,
    val prev: String? = null,
    @SerialName("faved_seq") val favedSeq: Long? = null,
    @SerialName("revision_id") val revisionId: Long? = null,
    @SerialName("file_id") val fileId: Long? = null,
) {
    val displayTitle: String get() = title?.takeIf { it.isNotBlank() } ?: "Untitled"
    /** Thumbnails only exist for images, so skip a video/archive main file. */
    val thumbUrl: String? get() = (listOfNotNull(file) + attachments).firstOrNull { it.isImage && it.thumbUrl != null }?.thumbUrl
    val allFiles: List<PawFile>
        get() {
            val list = mutableListOf<PawFile>()
            file?.takeIf { !it.isEmpty }?.let { list += it }
            attachments.filter { !it.isEmpty }.forEach { a ->
                if (list.none { it.path != null && it.path == a.path }) list += a
            }
            return list
        }
    val images: List<PawFile> get() = allFiles.filter { it.isImage }
    val videos: List<PawFile> get() = allFiles.filter { it.isVideo }
    val others: List<PawFile> get() = allFiles.filter { !it.isImage && !it.isVideo }
    val downloadable: List<PawFile> get() = allFiles.filter { it.downloadUrl != null }
    val attachmentCount: Int get() = allFiles.size

    val embedUrl: String? get() = (embed as? JsonObject)?.get("url")?.jsonPrimitive?.contentOrNull
    val embedSubject: String? get() = (embed as? JsonObject)?.get("subject")?.jsonPrimitive?.contentOrNull
    val embedDescription: String? get() = (embed as? JsonObject)?.get("description")?.jsonPrimitive?.contentOrNull
}

@Serializable
data class Creator(
    val id: String,
    val name: String = "",
    val service: String = "",
    @SerialName("public_id") val publicId: String? = null,
    @Serializable(with = FlexTimeSerializer::class) val indexed: String? = null,
    @Serializable(with = FlexTimeSerializer::class) val updated: String? = null,
    val favorited: Int? = null,
    @SerialName("ever_imported") val everImported: Boolean? = null,
    @SerialName("relation_id") val relationId: Long? = null,
    @SerialName("faved_seq") val favedSeq: Long? = null,
    @SerialName("last_imported") val lastImported: String? = null,
) {
    val iconUrl: String get() = "$BASE_URL/icons/$service/$id"
    val bannerUrl: String get() = "$BASE_URL/banners/$service/$id"
    val remoteUrl: String
        get() = when (service) {
            "patreon" -> "https://www.patreon.com/user?u=$id"
            "fanbox" -> "https://www.fanbox.cc/@${publicId ?: id}"
            "discord" -> "https://discord.com/channels/$id"
            else -> "$BASE_URL/$service/user/$id"
        }
}

@Serializable
data class Tag(val tag: String, @SerialName("post_count") val postCount: Int = 0)

@Serializable
data class Comment(
    val id: String,
    @SerialName("parent_id") val parentId: String? = null,
    val commenter: String? = null,
    @SerialName("commenter_name") val commenterName: String? = null,
    val content: String? = null,
    val published: String? = null,
)

@Serializable
data class Announcement(
    val id: Long? = null,
    val service: String? = null,
    @SerialName("user_id") val userId: String? = null,
    val hash: String? = null,
    val content: String? = null,
    val added: String? = null,
    val published: String? = null,
)

@Serializable
data class Fancard(
    val id: Long? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("file_id") val fileId: Long? = null,
    val hash: String? = null,
    val ext: String? = null,
    val mime: String? = null,
    val size: Long? = null,
    val added: String? = null,
    val path: String? = null,
) {
    /** The site serves fancards from the thumbnail host; storage-node URLs 404 for them. */
    val url: String?
        get() = path?.let { "$IMG_URL/thumbnail/data${PawFile.thumbPath(it)}" } ?: hash?.takeIf { it.length >= 4 }?.let { h ->
            val e = ext?.let { if (it.startsWith('.')) it else ".$it" } ?: ""
            "$IMG_URL/thumbnail/data/${h.substring(0, 2)}/${h.substring(2, 4)}/$h$e"
        }
}

@Serializable
data class HashResult(
    val id: Long? = null,
    val hash: String? = null,
    val mime: String? = null,
    val ext: String? = null,
    val size: Long? = null,
    val added: String? = null,
    val posts: List<Post> = emptyList(),
)

/** Scraped from HTML pages (no JSON endpoint). */
data class PopularPage(
    val posts: List<Post>,
    val heading: String,
    val rangeLabel: String,
    val dayPrev: String?, val dayNext: String?, val dayCurrent: String?,
    val weekPrev: String?, val weekNext: String?, val weekCurrent: String?,
    val monthPrev: String?, val monthNext: String?, val monthCurrent: String?,
    val maxOffset: Int,
)

data class Dm(
    val user: String,
    val service: String,
    val userId: String,
    val contentHtml: String,
    val added: String,
)

data class Service(val id: String, val label: String)

val SERVICES = listOf(
    Service("patreon", "Patreon"),
    Service("fanbox", "Fanbox"),
    Service("discord", "Discord"),
)

fun serviceLabel(s: String) = SERVICES.firstOrNull { it.id == s }?.label ?: s.replaceFirstChar { it.uppercase() }

private val isoFormats = listOf(
    DateTimeFormatter.ISO_LOCAL_DATE_TIME,
    DateTimeFormatter.ISO_OFFSET_DATE_TIME,
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
    DateTimeFormatter.ISO_LOCAL_DATE,
)

fun parseTime(s: String?): LocalDateTime? {
    if (s.isNullOrBlank()) return null
    for (f in isoFormats) {
        try {
            return when (f) {
                DateTimeFormatter.ISO_OFFSET_DATE_TIME -> java.time.OffsetDateTime.parse(s, f).toLocalDateTime()
                DateTimeFormatter.ISO_LOCAL_DATE -> java.time.LocalDate.parse(s, f).atStartOfDay()
                else -> LocalDateTime.parse(s, f)
            }
        } catch (_: Exception) {}
    }
    return null
}

private val displayFmt = DateTimeFormatter.ofPattern("MMM d, yyyy")
private val displayFmtTime = DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm")

fun formatDate(s: String?, withTime: Boolean = false): String {
    val t = parseTime(s) ?: return s?.take(10) ?: ""
    return if (withTime) t.format(displayFmtTime) else t.format(displayFmt)
}

fun relativeTime(s: String?): String {
    val t = parseTime(s) ?: return ""
    val now = LocalDateTime.now(ZoneId.of("UTC"))
    val secs = java.time.Duration.between(t, now).seconds
    return when {
        secs < 60 -> "just now"
        secs < 3600 -> "${secs / 60}m ago"
        secs < 86400 -> "${secs / 3600}h ago"
        secs < 86400 * 30 -> "${secs / 86400}d ago"
        secs < 86400 * 365 -> "${secs / (86400 * 30)}mo ago"
        else -> "${secs / (86400 * 365)}y ago"
    }
}
