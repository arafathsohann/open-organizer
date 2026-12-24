package org.fossify.messages.organizer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.json.Json
import org.fossify.messages.extensions.config
import org.fossify.messages.helpers.MessagesReader
import org.fossify.messages.models.MessagesBackup
import org.fossify.messages.receivers.AutoBackupReceiver
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object EncryptedBackup {
    const val EXTENSION = ".oobk"
    private const val PREFS = "organizer_backup"
    private const val FOLDER = "folder"
    private const val SALT = "salt"
    private const val WRAPPED_KEY = "wrapped_key"
    private const val WRAP_IV = "wrap_iv"
    private const val LAST_RUN = "last_run"
    private const val ALIAS = "organizer_backup_wrap"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Call off the main thread. Returns false when there is nothing to back up. */
    fun write(context: Context, target: Uri, key: ByteArray, salt: ByteArray): Boolean {
        var messages = emptyList<MessagesBackup>()
        MessagesReader(context).getMessagesToExport(context.config.exportSms, context.config.exportMms) {
            messages = it
        }
        if (messages.isEmpty()) return false
        val plain = Json { encodeDefaults = true }.encodeToString(messages).toByteArray()
        context.contentResolver.openOutputStream(target, "wt")!!.use {
            it.write(BackupCrypto.encrypt(plain, key, salt))
        }
        return true
    }

    fun isAutomaticEnabled(context: Context) = prefs(context).contains(FOLDER)

    fun lastRun(context: Context) = prefs(context).getLong(LAST_RUN, 0L)

    /** Keeps only the derived key, itself encrypted by the Android Keystore; never the password. */
    fun enableAutomatic(context: Context, folder: Uri, password: CharArray) {
        val salt = BackupCrypto.newSalt()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, wrappingKey()) }
        val wrapped = cipher.doFinal(BackupCrypto.deriveKey(password, salt))
        prefs(context).edit()
            .putString(FOLDER, folder.toString())
            .putString(SALT, encode(salt))
            .putString(WRAPPED_KEY, encode(wrapped))
            .putString(WRAP_IV, encode(cipher.iv))
            .apply()
        schedule(context)
    }

    fun disableAutomatic(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context))
        prefs(context).edit().clear().apply()
    }

    fun schedule(context: Context) {
        if (!isAutomaticEnabled(context)) return
        context.getSystemService(AlarmManager::class.java).setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + AlarmManager.INTERVAL_HOUR,
            AlarmManager.INTERVAL_DAY,
            pendingIntent(context)
        )
    }

    /** Call off the main thread. */
    fun runAutomatic(context: Context) {
        val prefs = prefs(context)
        val tree = Uri.parse(prefs.getString(FOLDER, null) ?: return)
        val salt = decode(prefs.getString(SALT, null)!!)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.DECRYPT_MODE, wrappingKey(), GCMParameterSpec(128, decode(prefs.getString(WRAP_IV, null)!!)))
        }
        val key = cipher.doFinal(decode(prefs.getString(WRAPPED_KEY, null)!!))

        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        // one file per weekday, so at most seven are kept
        val name = "open-organizer-auto-${java.time.LocalDate.now().dayOfWeek.name.lowercase()}$EXTENSION"
        val target = findChild(context, tree, name)
            ?: DocumentsContract.createDocument(context.contentResolver, parent, "application/octet-stream", name)
            ?: return
        if (write(context, target, key, salt)) {
            prefs.edit().putLong(LAST_RUN, System.currentTimeMillis()).apply()
        }
    }

    private fun findChild(context: Context, tree: Uri, name: String): Uri? {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        context.contentResolver.query(children, columns, null, null, null)?.use {
            while (it.moveToNext()) {
                if (it.getString(1) == name) return DocumentsContract.buildDocumentUriUsingTree(tree, it.getString(0))
            }
        }
        return null
    }

    private fun wrappingKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            .apply { init(spec) }
            .generateKey()
    }

    private fun pendingIntent(context: Context) = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, AutoBackupReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun decode(text: String) = Base64.decode(text, Base64.NO_WRAP)
}
