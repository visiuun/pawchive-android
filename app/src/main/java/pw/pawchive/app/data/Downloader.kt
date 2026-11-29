package pw.pawchive.app.data

import android.Manifest
import android.app.Activity
import android.app.DownloadManager
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Downloads through the system DownloadManager into Downloads/Pawchive.
 * Filename format (required): "[artist] - <filename>_pawchive.<extension>"
 */
object Downloader {

    fun buildFileName(artist: String, originalName: String): String {
        val base = originalName.substringBeforeLast('.', originalName)
        val ext = originalName.substringAfterLast('.', "")
        val safeArtist = sanitize(artist).ifBlank { "unknown" }
        val safeBase = sanitize(base).ifBlank { "file" }
        return if (ext.isNotBlank()) "[$safeArtist] - ${safeBase}_pawchive.${sanitize(ext)}" else "[$safeArtist] - ${safeBase}_pawchive"
    }

    private fun sanitize(s: String): String =
        s.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").trim().trim('.').take(120)

    /** Android 9 and older need WRITE_EXTERNAL_STORAGE for DownloadManager to write to public Downloads. */
    private fun ensureStoragePermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return true
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) return true
        context.findActivity()?.let { ActivityCompat.requestPermissions(it, arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), 42) }
        Toast.makeText(context, "Allow storage access, then tap download again", Toast.LENGTH_LONG).show()
        return false
    }

    private fun Context.findActivity(): Activity? {
        var c: Context? = this
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }

    fun download(context: Context, url: String, artist: String, fileName: String, cookieHeader: String? = null, quiet: Boolean = false): Long? {
        if (!ensureStoragePermission(context)) return null
        return try {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val name = buildFileName(artist, fileName)
            val uri = Uri.parse(url)
            val req = DownloadManager.Request(uri)
                .setTitle(name)
                .setDescription("Pawchive download")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .addRequestHeader("User-Agent", "Pawchive-Android/1.0")
                .addRequestHeader("Referer", "$BASE_URL/")
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "Pawchive/$name")
            // Only hand the session cookie to pawchive's own hosts.
            val host = uri.host.orEmpty()
            if (!cookieHeader.isNullOrBlank() && (host == "pawchive.pw" || host.endsWith(".pawchive.pw"))) {
                req.addRequestHeader("Cookie", cookieHeader)
            }
            val id = dm.enqueue(req)
            if (!quiet) Toast.makeText(context, "Downloading $name", Toast.LENGTH_SHORT).show()
            id
        } catch (e: Exception) {
            Toast.makeText(context, "Download failed: ${e.message}", Toast.LENGTH_LONG).show()
            null
        }
    }

    fun download(context: Context, file: PawFile, artist: String, cookieHeader: String? = null, quiet: Boolean = false): Long? {
        val url = file.downloadUrl ?: run {
            Toast.makeText(context, "No downloadable copy of this file", Toast.LENGTH_SHORT).show()
            return null
        }
        val name = file.name?.takeIf { it.isNotBlank() } ?: Uri.decode(url.substringBefore('?').substringAfterLast('/'))
        return download(context, url, artist, name, cookieHeader, quiet)
    }

    fun downloadAll(context: Context, files: List<PawFile>, artist: String, cookieHeader: String? = null): Int {
        if (!ensureStoragePermission(context)) return 0
        return files.count { it.downloadUrl != null && download(context, it, artist, cookieHeader, quiet = true) != null }
    }
}
