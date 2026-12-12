package `in`.nijatva.clock.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import `in`.nijatva.clock.R
import `in`.nijatva.clock.data.Alarm
import `in`.nijatva.clock.data.Alarms

@Composable
fun AlarmScreen() {
    val context = LocalContext.current
    var alarms by remember { mutableStateOf(Alarms.load(context)) }
    var adding by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.tab_alarm),
                style = MaterialTheme.typography.headlineMedium,
            )
            Button(onClick = { adding = true }) { Text(stringResource(R.string.add_alarm)) }
        }

        if (alarms.isEmpty()) {
            Text(
                text = stringResource(R.string.no_alarms),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn {
                items(alarms, key = { it.id }) { alarm ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = alarm.label(),
                                style = MaterialTheme.typography.displaySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            if (alarm.days.isNotEmpty()) {
                                Text(
                                    text = alarm.days,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        TextButton(onClick = {
                            Alarms.remove(context, alarm.id)
                            alarms = Alarms.load(context)
                        }) { Text(stringResource(R.string.delete)) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }

    if (adding) {
        TimePickerDialog(
            title = stringResource(R.string.add_alarm),
            onDismiss = { adding = false },
            onSave = { hour, minute, days ->
                val alarm = Alarm(id = System.currentTimeMillis(), hour = hour, minute = minute, days = days)
                Alarms.add(context, alarm)
                alarms = Alarms.load(context)
                adding = false
            },
        )
    }
}

/** Hour and minute, typed rather than dialled: a dial is a lot of code for two numbers. */
@Composable
fun TimePickerDialog(title: String, onDismiss: () -> Unit, onSave: (Int, Int, String) -> Unit) {
    var hour by remember { mutableStateOf("07") }
    var minute by remember { mutableStateOf("00") }
    // "Once" is an empty repeat list; "Every day" is all seven.
    var repeat by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberField(stringResource(R.string.hour), hour, 23) { hour = it }
                    NumberField(stringResource(R.string.minute), minute, 59) { minute = it }
                }
                Row(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    androidx.compose.material3.FilterChip(
                        selected = !repeat,
                        onClick = { repeat = false },
                        label = { Text(stringResource(R.string.once)) },
                    )
                    androidx.compose.material3.FilterChip(
                        selected = repeat,
                        onClick = { repeat = true },
                        label = { Text(stringResource(R.string.every_day)) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val h = hour.toIntOrNull() ?: 7
                val m = minute.toIntOrNull() ?: 0
                val days = if (repeat) "1,2,3,4,5,6,7" else ""
                onSave(h.coerceIn(0, 23), m.coerceIn(0, 59), days)
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun NumberField(label: String, value: String, max: Int, onChange: (String) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        androidx.compose.material3.OutlinedTextField(
            value = value,
            onValueChange = { input ->
                val digits = input.filter { it.isDigit() }.take(2)
                if (digits.isEmpty() || (digits.toIntOrNull() ?: 0) <= max) onChange(digits)
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
