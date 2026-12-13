package `in`.nijatva.clock.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import `in`.nijatva.clock.AlarmReceiver
import `in`.nijatva.clock.MainActivity
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * One alarm: an hour, a minute, and optionally a set of weekdays.
 *
 * Stored as JSON in SharedPreferences — a handful of records that must survive a reboot, which
 * is more than a preferences file needs to be good at and far less than a database would cost.
 */
data class Alarm(
    val id: Long,
    val hour: Int,
    val minute: Int,
    val days: String = "",
    val enabled: Boolean = true,
) {
    fun label(): String = "%02d:%02d".format(hour, minute)

    /** Calendar.DAY_OF_WEEK values this alarm repeats on. Empty means once, tomorrow. */
    fun repeatDays(): List<Int> =
        days.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }

    fun nextTrigger(from: Long = System.currentTimeMillis()): Long {
        val now = Calendar.getInstance().apply { timeInMillis = from }
        val target = Calendar.getInstance().apply {
            timeInMillis = from
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val repeat = repeatDays()
        if (repeat.isEmpty()) {
            if (target.timeInMillis <= now.timeInMillis) target.add(Calendar.DAY_OF_YEAR, 1)
            return target.timeInMillis
        }

        // Walk forward to the next day the alarm repeats on, at most a week.
        for (step in 0..7) {
            val candidate = Calendar.getInstance().apply {
                timeInMillis = from
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, step)
            }
            val weekday = candidate.get(Calendar.DAY_OF_WEEK)
            if (weekday in repeat && candidate.timeInMillis > now.timeInMillis) {
                return candidate.timeInMillis
            }
        }
        return target.timeInMillis
    }
}

object Alarms {

    private const val FILE = "alarms"
    private const val KEY = "list"

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun load(context: Context): List<Alarm> {
        val raw = prefs(context).getString(KEY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    add(
                        Alarm(
                            id = o.getLong("id"),
                            hour = o.getInt("hour"),
                            minute = o.getInt("minute"),
                            days = o.optString("days", ""),
                            enabled = o.optBoolean("enabled", true),
                        )
                    )
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun save(context: Context, alarms: List<Alarm>) {
        val array = JSONArray()
        alarms.forEach { a ->
            array.put(
                JSONObject()
                    .put("id", a.id)
                    .put("hour", a.hour)
                    .put("minute", a.minute)
                    .put("days", a.days)
                    .put("enabled", a.enabled)
            )
        }
        prefs(context).edit().putString(KEY, array.toString()).apply()
    }

    fun add(context: Context, alarm: Alarm) {
        save(context, load(context) + alarm)
        schedule(context, alarm)
    }

    fun remove(context: Context, id: Long) {
        cancel(context, id)
        save(context, load(context).filterNot { it.id == id })
    }

    /**
     * setAlarmClock is the one alarm API that is allowed to be exact without the user granting
     * SCHEDULE_EXACT_ALARM, because it is an alarm clock and the system shows it on the status
     * bar. It is also the only one that survives Doze the way a person expects an alarm to.
     */
    fun schedule(context: Context, alarm: Alarm) {
        if (!alarm.enabled) return
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val at = alarm.nextTrigger()

        val fire = PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            Intent(context, AlarmReceiver::class.java).putExtra(AlarmReceiver.EXTRA_ID, alarm.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val show = PendingIntent.getActivity(
            context,
            alarm.id.toInt() + 1000,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val info = AlarmManager.AlarmClockInfo(at, show)
        manager.setAlarmClock(info, fire)
    }

    fun cancel(context: Context, id: Long) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val fire = PendingIntent.getBroadcast(
            context,
            id.toInt(),
            Intent(context, AlarmReceiver::class.java).putExtra(AlarmReceiver.EXTRA_ID, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.cancel(fire)
    }

    /**
     * Snooze puts the same alarm back in nine minutes without touching the stored schedule,
     * so a repeating alarm still fires at its own time tomorrow.
     */
    fun snooze(context: Context, alarm: Alarm) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val at = System.currentTimeMillis() + 9 * 60_000L
        val fire = PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            Intent(context, AlarmReceiver::class.java).putExtra(AlarmReceiver.EXTRA_ID, alarm.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val show = PendingIntent.getActivity(
            context,
            alarm.id.toInt() + 1000,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), fire)
    }

    /**
     * Stop on a one-off alarm removes it; on a repeating one the next occurrence is already
     * scheduled by the receiver, so nothing else has to happen.
     */
    fun dismiss(context: Context, alarm: Alarm) {
        if (alarm.repeatDays().isEmpty()) {
            remove(context, alarm.id)
        }
    }

    /** Called after a reboot: the system forgets every alarm, so they are put back. */
    fun rescheduleAll(context: Context) {
        load(context).filter { it.enabled }.forEach { schedule(context, it) }
    }
}
