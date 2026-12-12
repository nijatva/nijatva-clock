package `in`.nijatva.clock.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import `in`.nijatva.clock.R

private data class Zone(val city: String, val id: String)

/** A short list, not every zone in the world: the ones a person in India actually checks. */
private val zones = listOf(
    Zone("Kolkata", "Asia/Kolkata"),
    Zone("Dubai", "Asia/Dubai"),
    Zone("London", "Europe/London"),
    Zone("New York", "America/New_York"),
    Zone("Tokyo", "Asia/Tokyo"),
    Zone("Sydney", "Australia/Sydney"),
)

@Composable
fun ClockScreen() {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    // One tick a second, and only while this screen is on show.
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Text(
            text = stringResource(R.string.local_time),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = time(now, TimeZone.getDefault().id, withSeconds = true),
            style = MaterialTheme.typography.displayLarge,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = date(now, TimeZone.getDefault().id),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 24.dp),
        )

        Text(
            text = stringResource(R.string.world_clock),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(zones, key = { it.id }) { zone ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(zone.city, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = offset(zone.id),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = time(now, zone.id, withSeconds = false),
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

private fun time(millis: Long, zoneId: String, withSeconds: Boolean): String {
    val pattern = if (withSeconds) "HH:mm:ss" else "HH:mm"
    return SimpleDateFormat(pattern, Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone(zoneId)
    }.format(Date(millis))
}

private fun date(millis: Long, zoneId: String): String =
    SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).apply {
        timeZone = TimeZone.getTimeZone(zoneId)
    }.format(Date(millis))

/** "+5:30" — the offset from the phone's own zone, which is what a world clock is for. */
private fun offset(zoneId: String): String {
    val target = TimeZone.getTimeZone(zoneId)
    val here = TimeZone.getDefault()
    val minutes = (target.rawOffset + target.dstSavings - here.rawOffset - here.dstSavings) / 60000
    if (minutes == 0) return "same as here"
    val sign = if (minutes > 0) "+" else "-"
    val abs = kotlin.math.abs(minutes)
    return "$sign${abs / 60}:${String.format(Locale.US, "%02d", abs % 60)}"
}
