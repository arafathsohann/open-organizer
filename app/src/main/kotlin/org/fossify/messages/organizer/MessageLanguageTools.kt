package org.fossify.messages.organizer

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import org.fossify.commons.extensions.toast
import org.fossify.messages.R

/** Uses what is already on the phone, so no message text leaves through this app's own code. */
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
}
