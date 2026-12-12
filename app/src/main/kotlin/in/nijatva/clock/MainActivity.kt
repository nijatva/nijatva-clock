package `in`.nijatva.clock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import `in`.nijatva.clock.ui.AlarmScreen
import `in`.nijatva.clock.ui.ClockScreen
import `in`.nijatva.clock.ui.NijatvaTheme
import `in`.nijatva.clock.ui.StopwatchScreen
import `in`.nijatva.clock.ui.TimerScreen

class MainActivity : ComponentActivity() {

    /**
     * On API 33 and later a notification is silent until the user agrees to it, and an alarm
     * that never appears is worse than one that asks once. Asked at first launch, not when the
     * alarm fires.
     */
    private val askForNotifications =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            askForNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            NijatvaTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    App()
                }
            }
        }
    }
}

private enum class Tab(val labelRes: Int) {
    Clock(R.string.tab_clock),
    Alarm(R.string.tab_alarm),
    Timer(R.string.tab_timer),
    Stopwatch(R.string.tab_stopwatch),
}

@Composable
private fun App() {
    var current by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = current == index,
                        onClick = { current = index },
                        icon = { Text(tab.name.take(1)) },
                        label = { Text(stringResource(tab.labelRes)) },
                    )
                }
            }
        },
    ) { inner ->
        Surface(
            modifier = Modifier.fillMaxSize().padding(inner),
            color = MaterialTheme.colorScheme.background,
        ) {
            when (Tab.entries[current]) {
                Tab.Clock -> ClockScreen()
                Tab.Alarm -> AlarmScreen()
                Tab.Timer -> TimerScreen()
                Tab.Stopwatch -> StopwatchScreen()
            }
        }
    }
}
