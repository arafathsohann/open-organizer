package org.fossify.messages.organizer

import android.app.Activity
import android.app.AlertDialog
import android.text.InputType
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.models.Conversation

object ServerDialog {
    fun show(activity: Activity) {
        val settings = Backend.settings(activity)
        val url = EditText(activity).apply {
            setHint(R.string.server_address)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setText(settings.url)
        }
        val key = EditText(activity).apply {
            setHint(R.string.server_key)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setText(settings.key)
        }
        val share = CheckBox(activity).apply {
            setText(R.string.share_corrections)
            isChecked = settings.shareCorrections
        }
        val padding = activity.resources.getDimensionPixelSize(org.fossify.commons.R.dimen.activity_margin)
        val layout = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, 0, padding, 0)
            addView(url)
            addView(key)
            addView(share)
        }

        fun save(): Boolean {
            val address = url.text.toString().trim()
            if (!Backend.isAllowedUrl(address)) {
                activity.toast(R.string.server_needs_https)
                return false
            }
            Backend.save(activity, Backend.Settings(address, key.text.toString(), share.isChecked))
            return true
        }

        AlertDialog.Builder(activity)
            .setTitle(R.string.own_server)
            .setMessage(R.string.own_server_explanation)
            .setView(layout)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .setPositiveButton(org.fossify.commons.R.string.ok) { _, _ -> save() }
            .setNeutralButton(R.string.update_lists) { _, _ ->
                if (save() && Backend.settings(activity).configured) {
                    ensureBackgroundThread {
                        try {
                            Backend.updateModel(activity)
                            activity.toast(R.string.lists_updated)
                        } catch (e: Exception) {
                            activity.showErrorToast(e)
                        }
                    }
                }
            }
            .show()
    }
}

object MoveToFolderDialog {
    private val choices = listOf(
        OrganizerFolder.PERSONAL to R.string.organizer_personal,
        OrganizerFolder.TRANSACTIONS to R.string.organizer_transactions,
        OrganizerFolder.PROMOTIONS to R.string.organizer_promotions,
        OrganizerFolder.SPAM to R.string.organizer_spam,
    )

    fun show(activity: Activity, conversations: List<Conversation>, onMoved: () -> Unit) {
        val title = conversations.singleOrNull()?.let {
            val verdict = ClassifierStore.classify(activity, it.phoneNumber, it.snippet)
            val folder = activity.getString(choices.first { choice -> choice.first == verdict.folder }.second)
            val reason = activity.resources.getStringArray(R.array.verdict_reasons)[verdict.reason.ordinal]
            activity.getString(R.string.sorted_as, folder, verdict.confidence, reason)
        } ?: activity.getString(R.string.move_to_folder)

        AlertDialog.Builder(activity)
            .setTitle(title)
            .setItems(choices.map { activity.getString(it.second) }.toTypedArray()) { _, index ->
                val folder = choices[index].first
                ensureBackgroundThread {
                    conversations.forEach { ClassifierStore.learn(activity, it.phoneNumber, it.snippet, folder) }
                    activity.runOnUiThread(onMoved)

                    val settings = Backend.settings(activity)
                    if (settings.configured && settings.shareCorrections) {
                        try {
                            conversations.filterNot { it.isGroupConversation }
                                .forEach { Backend.sendCorrection(activity, it.phoneNumber, it.snippet, folder) }
                        } catch (e: Exception) {
                            activity.showErrorToast(e)
                        }
                    }
                }
            }
            .show()
    }
}
