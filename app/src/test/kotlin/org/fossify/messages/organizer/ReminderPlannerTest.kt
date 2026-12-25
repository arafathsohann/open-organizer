package org.fossify.messages.organizer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class ReminderPlannerTest {
    private val now = LocalDateTime.of(2026, 12, 1, 10, 0)

    private fun remindAt(body: String) = InsightExtractor.extract(body, now)?.let { ReminderPlanner.remindAt(it, now) }

    @Test fun billRemindsTheDayBefore() {
        assertEquals(LocalDateTime.of(2026, 12, 9, 9, 0), remindAt("Your bill of Rs 500 is due on 10/12/2026"))
    }

    @Test fun appointmentRemindsThreeHoursBefore() {
        assertEquals(LocalDateTime.of(2026, 12, 5, 13, 0), remindAt("Appointment with Dr. Rahman on 5 Dec at 4 pm"))
    }

    @Test fun flightIsTravel() {
        assertEquals(LocalDateTime.of(2026, 12, 20, 4, 30), remindAt("Your flight departs 20 Dec 07:30"))
    }

    @Test fun pastEventIsIgnored() {
        assertNull(remindAt("Appointment on 5/11/2026 at 4 pm"))
    }

    @Test fun ordinaryPaymentMakesNoReminder() {
        assertNull(remindAt("Rs 500 debited from your account"))
    }
}
