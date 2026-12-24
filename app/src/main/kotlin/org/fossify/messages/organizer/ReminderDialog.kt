package org.fossify.messages.organizer

import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.text.format.DateFormat
import android.widget.EditText
import org.fossify.commons.extensions.toast
import org.fossify.messages.R
import java.time.LocalDateTime
import java.time.ZoneId

/** Asks for a title, date and time, then saves the reminder. */
object ReminderDialog {
    fun show(activity: Activity, title: String = "", initial: LocalDateTime? = null, onSaved: () -> Unit = {}) {
        val start = initial?.takeIf { it.isAfter(LocalDateTime.now()) } ?: LocalDateTime.now().plusHours(1)
        val input = EditText(activity).apply {
            setText(title)
            setHint(R.string.reminder_title)
        }

        AlertDialog.Builder(activity)
            .setTitle(R.string.add_reminder)
            .setView(input)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .setPositiveButton(org.fossify.commons.R.string.ok) { _, _ ->
                val text = input.text.toString().trim()
                if (text.isEmpty()) {
                    activity.toast(R.string.reminder_title)
                } else {
                    pickTime(activity, text, start, onSaved)
                }
            }
            .show()
    }

    private fun pickTime(activity: Activity, title: String, start: LocalDateTime, onSaved: () -> Unit) {
        DatePickerDialog(activity, { _, year, month, day ->
            TimePickerDialog(activity, { _, hour, minute ->
                val time = LocalDateTime.of(year, month + 1, day, hour, minute)
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                if (time <= System.currentTimeMillis()) {
                    activity.toast(R.string.reminder_in_past)
                } else {
                    Reminders.add(activity, title, time)
                    onSaved()
                }
            }, start.hour, start.minute, DateFormat.is24HourFormat(activity)).show()
        }, start.year, start.monthValue - 1, start.dayOfMonth).show()
    }
}
