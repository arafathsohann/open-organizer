package org.fossify.messages.organizer

import android.content.Context
import org.fossify.commons.extensions.baseConfig
import org.fossify.messages.R

/**
 * Feeds the inbox palette into Fossify's theme settings, so every screen follows the
 * system's light or dark mode in the same colors.
 */
object OrganizerTheme {
    fun apply(context: Context) {
        context.baseConfig.apply {
            // off, or Android 12+ would replace these with the wallpaper colors
            isSystemThemeEnabled = false
            isGlobalThemeEnabled = false
            textColor = context.getColor(R.color.organizer_ink)
            backgroundColor = context.getColor(R.color.organizer_surface)
            primaryColor = context.getColor(R.color.organizer_accent)
            accentColor = context.getColor(R.color.organizer_accent)
        }
    }
}
