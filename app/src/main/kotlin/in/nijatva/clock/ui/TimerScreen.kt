package `in`.nijatva.clock.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import `in`.nijatva.clock.R

private val presets = listOf(1, 5, 10, 25)

@Composable
fun TimerScreen() {
    var remaining by remember { mutableLongStateOf(0L) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && remaining > 0) {
            delay(1000)
            remaining -= 1000
            if (remaining <= 0) running = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = clock(remaining),
            style = MaterialTheme.typography.displayLarge,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(vertical = 32.dp),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { minutes ->
                OutlinedButton(onClick = {
                    running = false
                    remaining = minutes * 60_000L
                }) { Text("$minutes") }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = { if (remaining > 0) running = !running },
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(if (running) R.string.pause else R.string.start))
            }
            OutlinedButton(
                onClick = { running = false; remaining = 0 },
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.reset)) }
        }
    }
}

internal fun clock(millis: Long): String {
    val total = (millis / 1000).coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "%02d:%02d".format(m, s)
}
