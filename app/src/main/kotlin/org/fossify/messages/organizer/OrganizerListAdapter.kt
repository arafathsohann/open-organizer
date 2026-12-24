package org.fossify.messages.organizer

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import org.fossify.commons.extensions.getProperTextColor

/** Two-line rows shared by the organizer screens. */
class OrganizerListAdapter(context: Context, rows: List<Pair<String, String>>) :
    ArrayAdapter<Pair<String, String>>(context, android.R.layout.simple_list_item_2, android.R.id.text1, rows) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = super.getView(position, convertView, parent)
        val (title, detail) = getItem(position)!!
        val color = context.getProperTextColor()
        view.findViewById<TextView>(android.R.id.text1).apply {
            text = title
            setTextColor(color)
        }
        view.findViewById<TextView>(android.R.id.text2).apply {
            text = detail
            setTextColor(color)
            alpha = 0.7f
        }
        return view
    }
}
