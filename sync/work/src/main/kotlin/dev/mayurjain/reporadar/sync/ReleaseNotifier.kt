package dev.mayurjain.reporadar.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.mayurjain.reporadar.core.model.Release
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReleaseNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun notify(releases: List<Release>) {
        if (!canNotify()) return
        ensureChannel()
        val manager = NotificationManagerCompat.from(context)
        releases.forEach { release ->
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_radar)
                .setContentTitle(context.getString(R.string.release_notification_title, release.repoFullName))
                .setContentText(release.title)
                .setStyle(NotificationCompat.BigTextStyle().bigText(release.summary()))
                .setContentIntent(openRepo(release.repoFullName))
                .setGroup(GROUP)
                .setAutoCancel(true)
                .build()
            manager.notify(release.repoFullName.hashCode(), notification)
        }
        if (releases.size > 1) {
            val summary = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_radar)
                .setContentTitle(context.getString(R.string.release_summary_title, releases.size))
                .setStyle(
                    NotificationCompat.InboxStyle().also { style ->
                        releases.forEach { style.addLine("${it.repoFullName}  ${it.tagName}") }
                    },
                )
                .setGroup(GROUP)
                .setGroupSummary(true)
                .setAutoCancel(true)
                .build()
            manager.notify(SUMMARY_ID, summary)
        }
    }

    private fun canNotify(): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.release_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.release_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Opens the repo screen through the app's deep link. */
    private fun openRepo(fullName: String): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, "$DEEP_LINK_BASE/$fullName".toUri())
            .setPackage(context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context,
            fullName.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun Release.summary(): String {
        val firstLines = body.orEmpty().lineSequence()
            .map { it.trim().removePrefix("#").removePrefix("*").removePrefix("-").trim() }
            .filter { it.isNotEmpty() }
            .take(3)
            .joinToString("\n")
        return listOf(title, firstLines).filter { it.isNotBlank() }.distinct().joinToString("\n")
    }

    companion object {
        const val CHANNEL_ID = "releases"
        const val DEEP_LINK_BASE = "reporadar://repo"
        private const val GROUP = "dev.mayurjain.reporadar.RELEASES"
        private const val SUMMARY_ID = 0
    }
}
