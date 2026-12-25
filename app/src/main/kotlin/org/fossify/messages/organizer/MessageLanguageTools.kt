package org.fossify.messages.organizer

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import java.util.Locale

/**
 * Read aloud stays on the phone. Translation goes to your own server if you set one up,
 * and otherwise to a translator app.
 */
object MessageLanguageTools {
    private var speech: TextToSpeech? = null

    fun readAloud(context: Context, text: String) {
        stop()
        speech = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                speech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "message")
            } else {
                context.toast(R.string.read_aloud_unavailable)
            }
        }
    }

    fun stop() {
        speech?.shutdown()
        speech = null
    }

    fun translate(activity: Activity, text: String) {
        if (Backend.settings(activity).configured) {
            translateOnServer(activity, text)
            return
        }

        val intent = Intent(Intent.ACTION_PROCESS_TEXT)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_PROCESS_TEXT, text)
            .putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
        try {
            activity.startActivity(Intent.createChooser(intent, activity.getString(R.string.translate)))
        } catch (_: ActivityNotFoundException) {
            activity.toast(R.string.no_translator)
        }
    }

    private fun translateOnServer(activity: Activity, text: String) {
        activity.toast(R.string.translating)
        ensureBackgroundThread {
            try {
                val translated = Backend.translate(activity, text, Locale.getDefault().language)
                activity.runOnUiThread {
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        AlertDialog.Builder(activity)
                            .setTitle(R.string.translate)
                            .setMessage(translated)
                            .setPositiveButton(org.fossify.commons.R.string.ok, null)
                            .show()
                    }
                }
            } catch (e: Exception) {
                activity.showErrorToast(e)
            }
        }
    }
}
