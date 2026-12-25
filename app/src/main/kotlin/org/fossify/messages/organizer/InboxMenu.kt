package org.fossify.messages.organizer

import android.content.Intent
import android.net.Uri
import androidx.appcompat.widget.SearchView
import org.fossify.commons.activities.ManageBlockedNumbersActivity
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.activities.SimpleActivity
import org.fossify.messages.extensions.conversationsDB
import org.fossify.messages.extensions.markThreadMessagesRead

private const val SOURCE_URL = "https://github.com/arafathsohann/open-organizer"

/** Inbox menu items added on top of Fossify's. */
object InboxMenu {
    fun markAllRead(activity: SimpleActivity, done: () -> Unit) = ensureBackgroundThread {
        activity.conversationsDB.getNonArchived().filter { !it.read }.forEach {
            activity.markThreadMessagesRead(it.threadId)
            activity.conversationsDB.markRead(it.threadId)
        }
        activity.runOnUiThread(done)
    }

    fun openBlocked(activity: SimpleActivity) =
        activity.startActivity(Intent(activity, ManageBlockedNumbersActivity::class.java))

    fun invite(activity: SimpleActivity) {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, activity.getString(R.string.invite_text, SOURCE_URL))
        activity.startActivity(Intent.createChooser(send, activity.getString(R.string.invite_friends)))
    }

    fun feedback(activity: SimpleActivity) {
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$SOURCE_URL/issues")))
        } catch (e: Exception) {
            activity.showErrorToast(e)
        }
    }

    /** Draws the expanded search box as a rounded field in the inbox colors. */
    fun styleSearch(search: SearchView) {
        val context = search.context
        search.queryHint = context.getString(R.string.search_messages)
        search.findViewById<android.view.View>(androidx.appcompat.R.id.search_plate)?.background = null
        search.findViewById<android.view.View>(androidx.appcompat.R.id.search_edit_frame)
            ?.setBackgroundResource(R.drawable.organizer_search_field)
        search.findViewById<android.widget.EditText>(androidx.appcompat.R.id.search_src_text)?.apply {
            setTextColor(context.getColor(R.color.organizer_ink))
            setHintTextColor(context.getColor(R.color.organizer_secondary))
            textSize = 16f
        }
    }
}
