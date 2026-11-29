package pw.pawchive.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.navigation.NavHostController
import pw.pawchive.app.data.BASE_URL

/** Open a URL: internal pawchive links are routed in-app, everything else in a Custom Tab. */
fun openUrl(context: Context, url: String, nav: NavHostController? = null) {
    if (nav != null && url.startsWith(BASE_URL)) {
        Routes.fromWebUrl(url)?.let { nav.navigate(it); return }
    }
    try {
        CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, Uri.parse(url))
    } catch (_: Exception) {
        try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: Exception) { Toast.makeText(context, "No app can open this link", Toast.LENGTH_SHORT).show() }
    }
}

fun shareText(context: Context, text: String, title: String = "Share") {
    val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
    context.startActivity(Intent.createChooser(i, title))
}

fun copyText(context: Context, text: String, label: String = "Pawchive") {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    cm.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
    Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
}

fun humanSize(bytes: Long?): String {
    bytes ?: return ""
    val units = arrayOf("B", "KB", "MB", "GB")
    var v = bytes.toDouble(); var i = 0
    while (v >= 1024 && i < units.size - 1) { v /= 1024; i++ }
    return if (i == 0) "$bytes B" else String.format("%.1f %s", v, units[i])
}
