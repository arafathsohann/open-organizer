package org.fossify.messages.organizer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.fossify.messages.receivers.ReminderReceiver
import org.json.JSONArray
import org.json.JSONObject

data class Reminder(val id: Int, val title: String, val timeMillis: Long)

/** Stored in their own preference file; SMS/MMS storage is never touched. */
object Reminders {
    const val EXTRA_ID = "reminder_id"
    private const val PREFS = "organizer_reminders"
    private const val KEY = "reminders"

    fun all(context: Context): List<Reminder> {
        val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return emptyList()
        val array = JSONArray(json)
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            Reminder(item.getInt("id"), item.getString("title"), item.getLong("time"))
        }.sortedBy { it.timeMillis }
    }

    @Synchronized
    fun add(context: Context, title: String, timeMillis: Long) {
        val reminders = all(context)
        val reminder = Reminder((reminders.maxOfOrNull { it.id } ?: 0) + 1, title, timeMillis)
        save(context, reminders + reminder)
        schedule(context, reminder)
    }

    @Synchronized
    fun remove(context: Context, id: Int) {
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context, id))
        save(context, all(context).filter { it.id != id })
    }

    fun rescheduleAll(context: Context) {
        val now = System.currentTimeMillis()
        all(context).filter { it.timeMillis > now }.forEach { schedule(context, it) }
    }

    private fun save(context: Context, reminders: List<Reminder>) {
        val array = JSONArray()
        reminders.forEach {
            array.put(JSONObject().put("id", it.id).put("title", it.title).put("time", it.timeMillis))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
    }

    private fun schedule(context: Context, reminder: Reminder) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val intent = pendingIntent(context, reminder.id)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.timeMillis, intent)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.timeMillis, intent)
        }
    }

    private fun pendingIntent(context: Context, id: Int) = PendingIntent.getBroadcast(
        context,
        id,
        Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_ID, id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
