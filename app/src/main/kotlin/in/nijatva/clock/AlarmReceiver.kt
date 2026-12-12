package `in`.nijatva.clock

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import `in`.nijatva.clock.data.Alarms

/**
 * Fires the notification an alarm clock shows. A full-screen alarm UI and a ringtone come next;
 * this is the part that has to exist for the alarm to be an alarm at all.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, 0L)
        val alarm = Alarms.load(context).firstOrNull { it.id == id } ?: return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.alarm_fires), NotificationManager.IMPORTANCE_HIGH)
        )

        // A full-screen intent, so an alarm looks like an alarm even when the phone is locked.
        val open = PendingIntent.getActivity(
            context,
            id.toInt(),
            AlarmActivity.intent(context, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(context.getString(R.string.alarm_fires))
            .setContentText(alarm.label())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(open)
            .setFullScreenIntent(open, true)
            .build()

        manager.notify(id.toInt(), notification)

        // Put it back for tomorrow, so a daily alarm keeps going.
        Alarms.schedule(context, alarm)
    }

    companion object {
        const val EXTRA_ID = "alarm_id"
        private const val CHANNEL = "alarms"
    }
}
