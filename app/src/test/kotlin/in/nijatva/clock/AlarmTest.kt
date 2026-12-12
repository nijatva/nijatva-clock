package `in`.nijatva.clock

import `in`.nijatva.clock.data.Alarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * The one piece of this app that can be wrong without looking wrong: when the alarm is due.
 * A clock that fires an hour late still looks fine on screen.
 */
class AlarmTest {

    /** A fixed moment: Wednesday 12 March 2025, 10:00 local. */
    private fun at(hour: Int, minute: Int, dayOffset: Int = 0): Long =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, 2025)
            set(Calendar.MONTH, Calendar.MARCH)
            set(Calendar.DAY_OF_MONTH, 12)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, dayOffset)
        }.timeInMillis

    private fun hourOf(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)

    private fun dayOf(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.DAY_OF_YEAR)

    @Test
    fun `a one-off alarm later today fires today`() {
        val alarm = Alarm(id = 1, hour = 18, minute = 30)
        val next = alarm.nextTrigger(from = at(10, 0))
        assertEquals(18, hourOf(next))
        assertEquals(dayOf(at(10, 0)), dayOf(next))
    }

    @Test
    fun `a one-off alarm whose time has passed fires tomorrow`() {
        val alarm = Alarm(id = 1, hour = 7, minute = 0)
        val next = alarm.nextTrigger(from = at(10, 0))
        assertEquals(7, hourOf(next))
        assertEquals(dayOf(at(10, 0, dayOffset = 1)), dayOf(next))
    }

    @Test
    fun `an alarm exactly now is pushed to tomorrow, not fired twice`() {
        val alarm = Alarm(id = 1, hour = 10, minute = 0)
        val next = alarm.nextTrigger(from = at(10, 0))
        assertTrue("should be in the future", next > at(10, 0))
    }

    @Test
    fun `a weekly alarm skips the days it does not repeat on`() {
        val wednesday = Calendar.WEDNESDAY
        // repeats on Friday only
        val alarm = Alarm(id = 1, hour = 9, minute = 0, days = "6")
        val next = alarm.nextTrigger(from = at(10, 0))
        val weekday = Calendar.getInstance().apply { timeInMillis = next }.get(Calendar.DAY_OF_WEEK)
        assertEquals("should land on Friday", Calendar.FRIDAY, weekday)
        assertEquals(9, hourOf(next))
        assertTrue(wednesday != weekday)
    }

    @Test
    fun `a weekly alarm today but earlier still fires today when the time has not passed`() {
        val alarm = Alarm(id = 1, hour = 23, minute = 0, days = "4") // Wednesday
        val next = alarm.nextTrigger(from = at(10, 0))
        assertEquals(23, hourOf(next))
        assertEquals(dayOf(at(10, 0)), dayOf(next))
    }

    @Test
    fun `a repeat list survives a round trip through a string`() {
        val alarm = Alarm(id = 1, hour = 7, minute = 15, days = "2,4,6")
        assertEquals(listOf(2, 4, 6), alarm.repeatDays())
    }

    @Test
    fun `junk in the repeat string is ignored rather than crashing`() {
        val alarm = Alarm(id = 1, hour = 7, minute = 15, days = "2, ,9,abc")
        assertEquals(listOf(2), alarm.repeatDays())
    }

    @Test
    fun `the label is always two digits`() {
        assertEquals("07:05", Alarm(id = 1, hour = 7, minute = 5).label())
        assertEquals("23:59", Alarm(id = 1, hour = 23, minute = 59).label())
    }
}
