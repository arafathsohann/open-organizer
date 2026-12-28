package org.fossify.messages.activities

import android.app.AlertDialog
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import androidx.activity.result.contract.ActivityResultContracts
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isUpsideDownCakePlus
import org.fossify.messages.R
import org.fossify.messages.databinding.ActivityOrganizerListBinding
import org.fossify.messages.dialogs.ImportMessagesDialog
import org.fossify.messages.models.MessagesBackup
import org.fossify.messages.models.MmsBackup
import org.fossify.messages.models.SmsBackup
import org.fossify.messages.organizer.BackupCrypto
import org.fossify.messages.organizer.EncryptedBackup
import org.fossify.messages.organizer.OrganizerListAdapter
import kotlinx.serialization.json.Json
import java.security.GeneralSecurityException
import java.text.DateFormat
import java.util.Date

class EncryptedBackupActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityOrganizerListBinding::inflate)
    private var password = CharArray(0)

    private val createFile =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
            if (uri != null) export(uri)
        }

    private val openFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) askPassword(confirm = false) { restore(uri) }
    }

    private val openFolder = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) enableAutomatic(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        binding.organizerToolbar.setTitle(R.string.encrypted_backup)
        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.organizerList))
        updateTextColors(binding.organizerWrapper)
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.organizerAppbar, NavigationIcon.Arrow, topBarColor = getProperBackgroundColor())
        refresh()
    }

    private fun refresh() {
        val automatic = EncryptedBackup.isAutomaticEnabled(this)
        val lastRun = EncryptedBackup.lastRun(this)
        val automaticDetail = when {
            !automatic -> getString(R.string.automatic_backup_off)
            lastRun == 0L -> getString(R.string.automatic_backup_on)
            else -> getString(R.string.automatic_backup_last, DateFormat.getDateTimeInstance().format(Date(lastRun)))
        }
        binding.organizerList.adapter = OrganizerListAdapter(
            this,
            listOf(
                getString(R.string.back_up_now) to getString(R.string.back_up_now_detail),
                getString(R.string.restore_backup) to getString(R.string.restore_backup_detail),
                getString(R.string.automatic_backup) to automaticDetail,
            )
        )
        binding.organizerList.setOnItemClickListener { _, _, position, _ ->
            when (position) {
                0 -> askPassword(confirm = true) { createFile.launch("open-organizer${EncryptedBackup.EXTENSION}") }
                1 -> openFile.launch(arrayOf("*/*"))
                else -> if (automatic) {
                    EncryptedBackup.disableAutomatic(this)
                    refresh()
                } else {
                    askPassword(confirm = true) { openFolder.launch(null) }
                }
            }
        }
    }

    private fun askPassword(confirm: Boolean, onEntered: () -> Unit) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setHint(R.string.backup_password)
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.backup_password)
            .setMessage(if (confirm) getString(R.string.backup_password_warning) else null)
            .setView(input)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .setPositiveButton(org.fossify.commons.R.string.ok) { _, _ ->
                val entered = input.text.toString().toCharArray()
                if (confirm && entered.size < MIN_PASSWORD) {
                    toast(R.string.backup_password_short)
                } else {
                    password = entered
                    onEntered()
                }
            }
            .show()
    }

    private fun export(uri: Uri) = runInBackground {
        val salt = BackupCrypto.newSalt()
        val written = EncryptedBackup.write(this, uri, BackupCrypto.deriveKey(password, salt), salt)
        toast(
            if (written) org.fossify.commons.R.string.exporting_successful
            else org.fossify.commons.R.string.no_entries_for_exporting
        )
    }

    private fun restore(uri: Uri) = runInBackground {
        val data = contentResolver.openInputStream(uri)!!.use { it.readBytes() }
        val messages = try {
            Json.decodeFromString<List<MessagesBackup>>(String(BackupCrypto.decrypt(data, password)))
        } catch (_: GeneralSecurityException) {
            toast(R.string.backup_wrong_password)
            return@runInBackground
        } catch (_: IllegalArgumentException) {
            toast(org.fossify.commons.R.string.invalid_file_format)
            return@runInBackground
        }
        // same workaround as the plain import on Android 14, see #191
        val restorable = if (isUpsideDownCakePlus()) {
            messages.map {
                when (it) {
                    is SmsBackup -> it.copy(subscriptionId = -1)
                    is MmsBackup -> it.copy(subscriptionId = -1)
                }
            }
        } else {
            messages
        }
        runOnUiThread { ImportMessagesDialog(this, restorable) }
    }

    private fun enableAutomatic(folder: Uri) = runInBackground {
        contentResolver.takePersistableUriPermission(
            folder,
            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        EncryptedBackup.enableAutomatic(this, folder, password)
        EncryptedBackup.runAutomatic(this)
        runOnUiThread { refresh() }
    }

    private fun runInBackground(work: () -> Unit) {
        ensureBackgroundThread {
            try {
                work()
            } catch (e: Exception) {
                showErrorToast(e)
            }
        }
    }

    private companion object {
        const val MIN_PASSWORD = 8
    }
}
