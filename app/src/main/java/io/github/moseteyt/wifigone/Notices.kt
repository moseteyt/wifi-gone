package io.github.moseteyt.wifigone

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

class Notices(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    init {
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(WATCH, context.getString(R.string.channel_watch), NotificationManager.IMPORTANCE_LOW)
                    .apply { setShowBadge(false) },
                NotificationChannel(ALERT, context.getString(R.string.channel_alert), NotificationManager.IMPORTANCE_HIGH)
                    .apply {
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0, 500, 250, 500, 250, 500)
                    },
            ),
        )
    }

    fun title(phase: Phase): String = context.getString(
        when (phase) {
            Phase.ON -> R.string.status_on
            Phase.LOST -> R.string.status_lost
            Phase.AWAY -> R.string.status_away
        },
    )

    fun watching(phase: Phase): Notification = Notification.Builder(context, WATCH)
        .setSmallIcon(R.drawable.ic_notice)
        .setContentTitle(title(phase))
        .setContentIntent(open())
        .setCategory(Notification.CATEGORY_SERVICE)
        .setOngoing(true)
        .setShowWhen(false)
        .build()

    fun update(phase: Phase) = manager.notify(ID_WATCH, watching(phase))

    fun gone(mobileData: Boolean) = alert(
        R.string.gone_title,
        if (mobileData) R.string.gone_mobile else R.string.gone_nothing,
    )

    fun back() = alert(R.string.back_title, R.string.back_text)

    fun test() = alert(R.string.test_title, R.string.test_text)

    fun clearAlert() = manager.cancel(ID_ALERT)

    /** Whether an alert would be seen or heard. */
    fun blocked(): Boolean = !manager.areNotificationsEnabled() ||
        manager.getNotificationChannel(ALERT)?.importance == NotificationManager.IMPORTANCE_NONE

    private fun alert(title: Int, text: Int) = manager.notify(
        ID_ALERT,
        Notification.Builder(context, ALERT)
            .setSmallIcon(R.drawable.ic_notice)
            .setContentTitle(context.getString(title))
            .setContentText(context.getString(text))
            .setStyle(Notification.BigTextStyle().bigText(context.getString(text)))
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(open())
            .addAction(Notification.Action.Builder(null, context.getString(R.string.network_settings), networks()).build())
            .setAutoCancel(true)
            .build(),
    )

    private fun open() = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE,
    )

    /** The panel with the switches of Wi-Fi and mobile data, or the Wi-Fi settings before Android 10. */
    private fun networks() = PendingIntent.getActivity(
        context, 1,
        Intent(if (Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIFI_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val WATCH = "watch"
        const val ALERT = "alert"
        const val ID_WATCH = 1
        const val ID_ALERT = 2
    }
}
