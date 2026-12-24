package org.fossify.messages.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.organizer.EncryptedBackup

class AutoBackupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        ensureBackgroundThread {
            try {
                EncryptedBackup.runAutomatic(context)
            } catch (e: Exception) {
                Log.e("AutoBackupReceiver", "Automatic backup failed", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
