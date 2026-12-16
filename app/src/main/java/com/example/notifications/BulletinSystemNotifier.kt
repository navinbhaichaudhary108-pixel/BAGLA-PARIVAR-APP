package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.domain.BulletinNotificationHelper

/**
 * Triggers native Android status-bar notifications for live Bagla Parivar
 * family bulletin notices with sound, vibration, and deep-link opening to
 * the Family Bulletin screen.
 */
object BulletinSystemNotifier {

    const val CHANNEL_ID = "bagla_family_bulletins_v1"
    const val EXTRA_OPEN_BULLETIN = "extra_open_bulletin"
    const val EXTRA_NOTICE_ID = "extra_bulletin_notice_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Bagla Parivar Notices",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Live announcements, blood needs, and important Bagla Parivar bulletins"
            enableLights(true)
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 220L, 120L, 220L)
            setSound(soundUri, audioAttributes)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showNoticeNotification(
        context: Context,
        notice: CommunityRecord,
        isGu: Boolean
    ) {
        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext)) return
        ensureChannel(appContext)

        val meta = BulletinNotificationHelper.categoryDisplayInfo(notice, isGu)
        val language = if (isGu) AppLanguage.GUJARATI else AppLanguage.ENGLISH
        val noticeTitle = notice.displayTitle(language).ifBlank { meta.label }
        val authorSuffix = notice.subtitle.trim().takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
        val bodyPreview = buildString {
            val details = notice.details.trim()
            if (details.isNotBlank()) {
                append(details.take(120))
                if (details.length > 120) append("...")
            } else if (notice.location.isNotBlank()) {
                append(notice.location.trim())
            } else {
                append(meta.label)
            }
            append(authorSuffix)
        }

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_BULLETIN, true)
            putExtra(EXTRA_NOTICE_ID, notice.id)
        }
        val requestCode = (notice.id.hashCode() and 0x7FFFFFFF).coerceAtLeast(1001)
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_bell)
            .setContentTitle("${meta.emoji} $noticeTitle")
            .setContentText(bodyPreview)
            .setSubText(meta.label)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(bodyPreview)
                    .setBigContentTitle("${meta.emoji} $noticeTitle")
            )
            .setPriority(
                if (meta.isUrgent) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH
            )
            .setCategory(
                if (meta.isUrgent) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_MESSAGE
            )
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        runCatching {
            NotificationManagerCompat.from(appContext).notify(requestCode, builder.build())
        }
    }
}
