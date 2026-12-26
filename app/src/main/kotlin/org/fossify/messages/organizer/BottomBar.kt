package org.fossify.messages.organizer

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.graphics.drawable.DrawableCompat
import org.fossify.messages.R
import org.fossify.messages.activities.InsightsActivity
import org.fossify.messages.activities.MainActivity
import org.fossify.messages.activities.RemindersActivity

/** The Messages / Reminders / Finance bar shared by the three main screens. */
object BottomBar {
    enum class Tab { MESSAGES, REMINDERS, FINANCE }

    /** [content] views are kept above the bar, including its system navigation padding. */
    fun setup(activity: Activity, bar: View, current: Tab, vararg content: View) {
        val items = listOf(
            R.id.bar_messages to Tab.MESSAGES,
            R.id.bar_reminders to Tab.REMINDERS,
            R.id.bar_finance to Tab.FINANCE,
        )
        items.forEach { (id, tab) ->
            bar.findViewById<TextView>(id).apply {
                val selected = tab == current
                val color = activity.getColor(if (selected) R.color.organizer_accent else R.color.organizer_ink)
                setTextColor(color)
                setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
                isSelected = selected
                tintTopDrawable(color)
                setOnClickListener { if (!selected) open(activity, tab) }
            }
        }

        val margins = content.map { (it.layoutParams as ViewGroup.MarginLayoutParams).bottomMargin }
        bar.addOnLayoutChangeListener { _, _, top, _, bottom, _, _, _, _ ->
            content.forEachIndexed { index, view ->
                val params = view.layoutParams as ViewGroup.MarginLayoutParams
                val wanted = margins[index] + bottom - top
                if (params.bottomMargin != wanted) {
                    params.bottomMargin = wanted
                    view.post { view.requestLayout() }
                }
            }
        }
    }

    private fun TextView.tintTopDrawable(color: Int) {
        val icon: Drawable? = compoundDrawablesRelative[1]
        if (icon != null) {
            val tinted = icon.mutate()
            DrawableCompat.setTint(tinted, color)
        }
    }

    private fun open(activity: Activity, tab: Tab) {
        val intent = when (tab) {
            Tab.MESSAGES -> Intent(activity, MainActivity::class.java)
            Tab.REMINDERS -> Intent(activity, RemindersActivity::class.java)
            Tab.FINANCE -> Intent(activity, InsightsActivity::class.java).putExtra(InsightsActivity.EXTRA_FINANCE, true)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        activity.startActivity(intent)
        if (activity !is MainActivity) activity.finish()
    }
}
