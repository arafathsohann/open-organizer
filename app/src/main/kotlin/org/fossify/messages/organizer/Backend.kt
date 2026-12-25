package org.fossify.messages.organizer

import android.content.Context
import org.fossify.messages.BuildConfig
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * The optional server you host yourself (see backend/). Nothing is sent anywhere until
 * an address is saved, and corrections are shared only if you also tick that box.
 */
object Backend {
    private const val PREFS = "organizer_backend"
    private const val TIMEOUT_MS = 20_000
    private const val MAX_RESPONSE = 8 * 1024 * 1024

    data class Settings(val url: String, val key: String, val shareCorrections: Boolean) {
        val configured get() = url.isNotEmpty()
    }

    fun settings(context: Context): Settings {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Settings(prefs.getString("url", "")!!, prefs.getString("key", "")!!, prefs.getBoolean("share", false))
    }

    fun save(context: Context, settings: Settings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("url", settings.url.trim().trimEnd('/'))
            .putString("key", settings.key.trim())
            .putBoolean("share", settings.shareCorrections)
            .apply()
    }

    /** Plain http would expose messages in transit, so only debug builds accept it. */
    fun isAllowedUrl(url: String) = url.isEmpty() || url.startsWith("https://") || (BuildConfig.DEBUG && url.startsWith("http://"))

    fun translate(context: Context, text: String, target: String): String {
        val body = JSONObject().put("text", text).put("target", target)
        return JSONObject(request(context, "/translate", body)).getString("text")
    }

    fun updateModel(context: Context) = ClassifierStore.saveShared(context, request(context, "/model"))

    fun sendCorrection(context: Context, sender: String, text: String, folder: OrganizerFolder) {
        val body = JSONObject().put("sender", SmartClassifier.senderKey(sender)).put("text", scrub(text)).put("folder", folder.name)
        request(context, "/feedback", body)
    }

    /** Removes numbers, links and email addresses. Names in the text are not detected. */
    fun scrub(text: String) = text
        .replace(Regex("(?i)(?:https?://|www\\.)\\S+"), "http://link")
        .replace(Regex("\\S+@\\S+"), "email")
        .replace(Regex("\\p{N}"), "0")

    private fun request(context: Context, path: String, body: JSONObject? = null): String {
        val settings = settings(context)
        check(settings.configured && isAllowedUrl(settings.url))
        val connection = URL(settings.url + path).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("X-API-Key", settings.key)
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toString().toByteArray()) }
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Server returned ${connection.responseCode}")
            }
            return connection.inputStream.use { stream ->
                val bytes = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val read = stream.read(buffer)
                    if (read < 0) break
                    bytes.write(buffer, 0, read)
                    if (bytes.size() > MAX_RESPONSE) throw IOException("Response too large")
                }
                bytes.toString("UTF-8")
            }
        } finally {
            connection.disconnect()
        }
    }
}
