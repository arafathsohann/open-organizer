package org.fossify.messages.organizer

import android.content.Context
import org.fossify.messages.R
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** When to remind about something found in a message. Pure. */
object ReminderPlanner {
    fun remindAt(insight: Insight, now: LocalDateTime): LocalDateTime? {
        val event = insight.dateTime ?: return null
        if (!event.isAfter(now) || event.isAfter(now.plusYears(1))) return null
        val preferred = when (insight.type) {
            InsightType.APPOINTMENT, InsightType.TRAVEL -> event.minusHours(HOURS_BEFORE)
            InsightType.BILL -> event.minusDays(1)
            InsightType.SHIPMENT -> event
            InsightType.TRANSACTION -> return null
        }
        return if (preferred.isAfter(now)) preferred else now.plusMinutes(1)
    }

    private const val HOURS_BEFORE = 3L
}

/** Creates reminders for new messages without being asked. Can be turned off in Reminders. */
object AutoReminders {
    private const val PREFS = "organizer_auto_reminders"
    private const val ENABLED = "enabled"

    fun isEnabled(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(ENABLED, enabled).apply()
    }

    fun onMessage(context: Context, sender: String, body: String, receivedMillis: Long) {
        if (!isEnabled(context)) return
        val folder = ClassifierStore.classify(context, sender, body).folder
        if (folder == OrganizerFolder.PROMOTIONS || folder == OrganizerFolder.SPAM) return

        val zone = ZoneId.systemDefault()
        val received = LocalDateTime.ofInstant(Instant.ofEpochMilli(receivedMillis), zone)
        val insight = InsightExtractor.extract(body, received) ?: return
        val time = ReminderPlanner.remindAt(insight, LocalDateTime.now()) ?: return

        val label = context.getString(
            when (insight.type) {
                InsightType.APPOINTMENT -> R.string.appointment
                InsightType.SHIPMENT -> R.string.shipment
                InsightType.BILL -> R.string.bill_due
                InsightType.TRAVEL -> R.string.travel
                InsightType.TRANSACTION -> return
            }
        )
        val title = listOfNotNull(label, sender, insight.amount, insight.reference).joinToString(" · ")
        // the event time is part of the title so a repeated message is recognised
        val titleWithTime = "$title · ${insight.dateTime.toString().replace('T', ' ')}"
        if (Reminders.all(context).none { it.title == titleWithTime }) {
            Reminders.add(context, titleWithTime, time.atZone(zone).toInstant().toEpochMilli())
        }
    }
}
