package pw.pawchive.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import pw.pawchive.app.Graph
import java.util.concurrent.TimeUnit

/**
 * Periodically checks favorite creators for posts added since the last check and
 * posts one notification per new post (grouped per creator).
 */
class NewPostsWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (!Graph.session.isLoggedIn) return Result.success()
        val prefs = ctx.getSharedPreferences("notify", Context.MODE_PRIVATE)
        val lastCheck = prefs.getString("last_check", null)
        val nowIso = java.time.LocalDateTime.now(java.time.ZoneOffset.UTC).withNano(0).toString()

        val creators = try { Graph.api.favoriteCreators() } catch (e: ApiException) {
            return if (e.code == 401) Result.success() else Result.retry()
        } catch (_: Exception) { return Result.retry() }

        if (lastCheck == null) {
            // First run after enabling: establish a baseline, don't spam old posts.
            prefs.edit().putString("last_check", nowIso).apply()
            return Result.success()
        }

        val since = parseTime(lastCheck) ?: return Result.success()
        var notified = 0
        for (c in creators) {
            // Skip creators that haven't changed since the last check.
            val updated = parseTime(c.updated)
            if (updated != null && !updated.isAfter(since)) continue
            val posts = try { Graph.api.creatorPosts(c.service, c.id, 0) } catch (_: Exception) { continue }
            val fresh = posts.filter { p -> parseTime(p.added ?: p.published)?.isAfter(since) == true }
                .sortedBy { it.added ?: it.published }
            if (fresh.isEmpty()) continue
            for (p in fresh.takeLast(5)) { notify(ctx, c, p); notified++ }
            if (fresh.size > 5) notifySummary(ctx, c, fresh.size)
            if (notified > 40) break
        }
        prefs.edit().putString("last_check", nowIso).apply()
        return Result.success()
    }

    private suspend fun notify(ctx: Context, c: Creator, p: Post) {
        if (!canNotify(ctx)) return
        val url = "$BASE_URL/${p.service}/user/${p.user}/post/${p.id}"
        val pi = PendingIntent.getActivity(
            ctx, url.hashCode(),
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(ctx.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val b = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(pw.pawchive.app.R.drawable.ic_notification)
            .setContentTitle(c.name.ifBlank { c.id })
            .setContentText(p.displayTitle)
            .setSubText(serviceLabel(p.service))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setGroup("creator:${c.service}/${c.id}")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        p.thumbUrl?.let { thumb ->
            try {
                val bmp = ImageLoader(ctx).execute(ImageRequest.Builder(ctx).data(thumb).allowHardware(false).build()).image?.toBitmap()
                if (bmp != null) b.setLargeIcon(bmp).setStyle(NotificationCompat.BigPictureStyle().bigPicture(bmp).bigLargeIcon(null as android.graphics.Bitmap?))
            } catch (_: Exception) {}
        }
        NotificationManagerCompat.from(ctx).notify("${p.service}/${p.id}".hashCode(), b.build())
    }

    private fun notifySummary(ctx: Context, c: Creator, count: Int) {
        if (!canNotify(ctx)) return
        val url = "$BASE_URL/${c.service}/user/${c.id}"
        val pi = PendingIntent.getActivity(ctx, url.hashCode(), Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(ctx.packageName), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(pw.pawchive.app.R.drawable.ic_notification)
            .setContentTitle(c.name.ifBlank { c.id })
            .setContentText("$count new posts")
            .setContentIntent(pi).setAutoCancel(true)
            .setGroup("creator:${c.service}/${c.id}").setGroupSummary(true)
            .build()
        NotificationManagerCompat.from(ctx).notify("summary/${c.service}/${c.id}".hashCode(), n)
    }

    companion object {
        const val CHANNEL = "new_posts"
        private const val WORK = "new_posts_check"

        fun ensureChannel(ctx: Context) {
            if (Build.VERSION.SDK_INT >= 26) {
                val nm = ctx.getSystemService(NotificationManager::class.java)
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL, "New posts from favorites", NotificationManager.IMPORTANCE_DEFAULT).apply {
                        description = "Notifies when a favorited creator has a new post"
                    },
                )
            }
        }

        fun canNotify(ctx: Context): Boolean =
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        /** Schedule (or reschedule) the periodic check. Minimum interval allowed by WorkManager is 15 minutes. */
        fun schedule(ctx: Context, intervalMinutes: Int) {
            ensureChannel(ctx)
            val req = PeriodicWorkRequestBuilder<NewPostsWorker>(intervalMinutes.coerceAtLeast(15).toLong(), TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.UPDATE, req)
            // Establish the baseline right away so the first periodic run can notify.
            WorkManager.getInstance(ctx).enqueueUniqueWork("$WORK.now", ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<NewPostsWorker>().build())
        }

        fun cancel(ctx: Context) {
            WorkManager.getInstance(ctx).cancelUniqueWork(WORK)
            ctx.getSharedPreferences("notify", Context.MODE_PRIVATE).edit().remove("last_check").apply()
        }

        /** Run a check immediately (used by the "Check now" button). */
        fun checkNow(ctx: Context) {
            ensureChannel(ctx)
            WorkManager.getInstance(ctx).enqueueUniqueWork("$WORK.manual", ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<NewPostsWorker>().build())
        }
    }
}
