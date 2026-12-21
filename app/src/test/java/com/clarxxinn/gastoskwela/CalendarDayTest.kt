package com.clarxxinn.gastoskwela

import android.content.Intent
import android.os.Looper
import com.clarxxinn.gastoskwela.utils.calendarDay
import java.time.LocalDate
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class CalendarDayTest {
    @Test
    fun dateAndTimezoneChangesRefreshWithoutDatabaseWrites() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        var today = LocalDate.of(2028, 2, 28)
        val days = context.calendarDay { today }.buffer(Channel.UNLIMITED).produceIn(this)
        try {
            withTimeout(5000) {
                assertEquals(today, days.receive())
                context.sendBroadcast(Intent(Intent.ACTION_TIME_TICK))
                shadowOf(Looper.getMainLooper()).idle()
                today = today.plusDays(1)
                context.sendBroadcast(Intent(Intent.ACTION_DATE_CHANGED))
                shadowOf(Looper.getMainLooper()).idle()
                assertEquals(today, days.receive())
                today = today.minusDays(1)
                context.sendBroadcast(Intent(Intent.ACTION_TIMEZONE_CHANGED))
                shadowOf(Looper.getMainLooper()).idle()
                assertEquals(today, days.receive())
            }
        } finally {
            days.cancel()
        }
    }
}
