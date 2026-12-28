package org.fossify.messages.activities

import android.app.AlertDialog
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.messages.R
import org.fossify.messages.databinding.ActivityOrganizerListBinding
import org.fossify.messages.organizer.AutoReminders
import org.fossify.messages.organizer.BottomBar
import org.fossify.messages.organizer.OrganizerListAdapter
import org.fossify.messages.organizer.ReminderDialog
import org.fossify.messages.organizer.Reminders
import java.text.DateFormat
import java.util.Date

class RemindersActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityOrganizerListBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        binding.organizerToolbar.setTitle(R.string.reminders)
        addMenuItem(binding.organizerToolbar.menu)
        addAutomaticItem(binding.organizerToolbar.menu)
        setupEdgeToEdge(padBottomSystem = listOf(binding.bottomBar.root))
        BottomBar.setup(this, binding.bottomBar.root, BottomBar.Tab.REMINDERS, binding.organizerWrapper)
        updateTextColors(binding.organizerWrapper)
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.organizerAppbar, NavigationIcon.Arrow, topBarColor = getProperBackgroundColor())
        refresh()
    }

    private fun addMenuItem(menu: Menu) {
        menu.add(R.string.add_reminder).apply {
            setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
            setOnMenuItemClickListener {
                ReminderDialog.show(this@RemindersActivity) { refresh() }
                true
            }
        }
    }

    private fun addAutomaticItem(menu: Menu) {
        menu.add(R.string.automatic_reminders).apply {
            isCheckable = true
            isChecked = AutoReminders.isEnabled(this@RemindersActivity)
            setOnMenuItemClickListener {
                it.isChecked = !it.isChecked
                AutoReminders.setEnabled(this@RemindersActivity, it.isChecked)
                true
            }
        }
    }

    private fun refresh() {
        val reminders = Reminders.all(this)
        val format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        binding.organizerPlaceholder.setText(R.string.no_reminders)
        binding.organizerPlaceholder.beVisibleIf(reminders.isEmpty())
        binding.organizerList.adapter =
            OrganizerListAdapter(this, reminders.map { it.title to format.format(Date(it.timeMillis)) })
        binding.organizerList.setOnItemClickListener { _, _, position, _ ->
            AlertDialog.Builder(this)
                .setMessage(reminders[position].title)
                .setNegativeButton(org.fossify.commons.R.string.cancel, null)
                .setPositiveButton(org.fossify.commons.R.string.delete) { _, _ ->
                    Reminders.remove(this, reminders[position].id)
                    refresh()
                }
                .show()
        }
    }
}
