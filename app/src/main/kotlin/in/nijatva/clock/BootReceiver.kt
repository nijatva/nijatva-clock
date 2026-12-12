package `in`.nijatva.clock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import `in`.nijatva.clock.data.Alarms

/** The system drops every pending alarm on a reboot. This puts them back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Alarms.rescheduleAll(context)
        }
    }
}
