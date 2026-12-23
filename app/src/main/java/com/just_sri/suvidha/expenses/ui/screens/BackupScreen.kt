package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.ui.components.HelpText
import com.just_sri.suvidha.expenses.ui.components.AppSheet
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.backup.BACKUP_MIME_TYPE
import com.just_sri.suvidha.expenses.backup.BackupFrequency
import com.just_sri.suvidha.expenses.backup.BackupJsonCodec
import com.just_sri.suvidha.expenses.backup.EncryptedBackup
import com.just_sri.suvidha.expenses.backup.BACKUP_FILE_NAME
import com.just_sri.suvidha.expenses.backup.BackupStatusStore
import com.just_sri.suvidha.expenses.backup.ContentBackupDestination
import com.just_sri.suvidha.expenses.backup.VerifiedBackupWriter
import com.just_sri.suvidha.expenses.backup.writeBackupToFolder
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.ConfirmDialog
import com.just_sri.suvidha.expenses.ui.components.InputField
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.components.displayDate
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.just_sri.suvidha.expenses.ui.components.AppSwitch

private const val MIN_PASSPHRASE_LENGTH: Int = 12
private const val NO_DESTINATION_LABEL: String = "Not set"
private const val SELECTED_FOLDER_LABEL: String = "Selected folder"
private const val SET_MODE: String = "set"
private const val BACKUP_NEXT: String = "backup"
private const val AUTO_NEXT: String = "auto"
private const val NO_LAST_BACKUP_LABEL: String = "No backup yet"
private const val BACKUP_TIME_PATTERN: String = "d MMM yyyy, HH:mm"

@Composable
internal fun BackupScreen(model: AppViewModel, back: () -> Unit) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf<String?>(null) }
    var afterSet by remember { mutableStateOf<String?>(null) }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var isPassphraseVisible by remember { mutableStateOf(false) }
    val passphraseTransformation: VisualTransformation = if (isPassphraseVisible) VisualTransformation.None else PasswordVisualTransformation()
    var error by remember { mutableStateOf<String?>(null) }
    var choosingFrequency by remember { mutableStateOf(false) }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)) { uri ->
        val bytes = model.pendingBackup; model.pendingBackup = null
        if (uri != null && bytes != null) model.perform("Encrypted backup saved") {
            try {
                withContext(Dispatchers.IO) { VerifiedBackupWriter(BackupStatusStore.recorder(context)).save(ContentBackupDestination(context.contentResolver, uri), bytes) }
            } finally { bytes.fill(0) }
        } else bytes?.fill(0)
    }
    LaunchedEffect(model.busy) { model.refreshLastBackup() }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) model.updateBackupDestination(persistFolderAccess(context, uri))
    }
    val openSetPassphrase: (String?) -> Unit = { next -> password = ""; confirm = ""; error = null; afterSet = next; mode = SET_MODE }
    val backupNow: () -> Unit = {
        val saved: CharArray? = model.loadRecoveryPassphrase()
        if (saved == null) openSetPassphrase(BACKUP_NEXT) else exportBackup(model, context, saved, create)
    }
    val toggleAutoBackup: (Boolean) -> Unit = { enabled ->
        when {
            !enabled -> model.disableAutoBackup()
            model.backupDestination == null -> model.message = "Choose a storage location first."
            !model.hasRecoveryPassphrase -> openSetPassphrase(AUTO_NEXT)
            else -> model.enableAutoBackup()
        }
    }
    PageColumn {
        PageHeader("Encrypted backup", back)
        PageList {
            item { SectionHeading("Backup") }
            item { Panel {
                LedgerRow(
                    avatar = false,
                    title = "Last backup",
                    subtitle = model.lastBackupMillis?.let { formatBackupTime(it, model) } ?: NO_LAST_BACKUP_LABEL,
                    trailing = {},
                    divider = true
                )
                LedgerRow(
                    avatar = false,
                    title = "Backup now",
                    subtitle = if (model.backupDestination == null) "Choose where to save, then back up" else "Save an encrypted copy to your storage location",
                    onClick = if (model.busy) null else backupNow,
                    trailing = {},
                    divider = true
                )
                LedgerRow(
                    avatar = false,
                    title = "Back up automatically",
                    subtitle = when {
                        model.autoBackupEnabled -> "Saves to your storage location ${model.backupFrequency.label.lowercase()}"
                        !model.hasRecoveryPassphrase -> "Requires a passphrase. Set one below."
                        else -> "Save a backup on a schedule"
                    },
                    trailing = { AppSwitch(model.autoBackupEnabled, toggleAutoBackup) },
                    divider = true
                )
                if (model.autoBackupEnabled) LedgerRow(
                    avatar = false,
                    title = "Backup frequency",
                    subtitle = "How often automatic backups run",
                    onClick = { choosingFrequency = true },
                    trailing = { Text(model.backupFrequency.label, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                    divider = true
                )
                LedgerRow(
                    avatar = false,
                    title = "Storage location",
                    subtitle = folderLabel(model.backupDestination),
                    trailing = { TextButton({ pickFolder.launch(null) }, enabled = !model.busy) { Text("Change", color = Ink, fontWeight = FontWeight.SemiBold) } }
                )
            } }
            item { SectionHeading("Security") }
            item { Panel {
                LedgerRow(
                    avatar = false,
                    title = if (model.hasRecoveryPassphrase) "Change passphrase" else "Set passphrase",
                    subtitle = if (model.hasRecoveryPassphrase) "Saved on this device. Older backups keep their old passphrase." else "Needed before your first backup.",
                    onClick = if (model.busy) null else { { openSetPassphrase(null) } },
                    trailing = {}
                )
            } }
        }
    }
    mode?.let {
        ConfirmDialog(passphraseTitle(model.hasRecoveryPassphrase), passphraseMessage(next = afterSet), if (model.hasRecoveryPassphrase) "Save passphrase" else "Set passphrase",
            { mode = null; password = ""; confirm = "" }, {
                when {
                    password.length < MIN_PASSPHRASE_LENGTH -> error = "Use at least $MIN_PASSPHRASE_LENGTH characters."
                    password != confirm -> error = "Passphrases do not match."
                    else -> {
                        val secret = password.toCharArray(); val next = afterSet
                        password = ""; confirm = ""; mode = null
                        model.saveRecoveryPassphrase(secret)
                        runAfterSet(next, model, context, create)
                    }
                }
            }, model.busy, error, content = {
                InputField(password, { password = it; error = null }, "Passphrase", keyboard = KeyboardOptions(keyboardType = KeyboardType.Password), transformation = passphraseTransformation)
                InputField(confirm, { confirm = it; error = null }, "Confirm passphrase", keyboard = KeyboardOptions(keyboardType = KeyboardType.Password), transformation = passphraseTransformation)
                Row(Modifier.fillMaxWidth().clickable { isPassphraseVisible = !isPassphraseVisible }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(isPassphraseVisible, { isPassphraseVisible = it })
                    Text("Show passphrase", color = Ink, fontSize = 14.sp)
                }
            })
    }
    if (choosingFrequency) AppSheet("Backup frequency", { choosingFrequency = false }) {
        Panel {
            BackupFrequency.values().forEachIndexed { index, option ->
                LedgerRow(
                    avatar = false,
                    title = option.label,
                    onClick = { model.updateBackupFrequency(option); choosingFrequency = false },
                    trailing = { RadioButton(selected = option == model.backupFrequency, onClick = null) },
                    divider = index < BackupFrequency.values().lastIndex
                )
            }
        }
    }
    RestorePreviewDialog(model) { model.completeOnboarding() }
}

private fun runAfterSet(next: String?, model: AppViewModel, context: Context, create: ActivityResultLauncher<String>) {
    when (next) {
        BACKUP_NEXT -> model.loadRecoveryPassphrase()?.let { exportBackup(model, context, it, create) }
        AUTO_NEXT -> model.enableAutoBackup()
    }
}

/** Shows the decrypted backup summary and applies it on confirm. Shared by Backup and the first-launch restore screen. */
@Composable
internal fun RestorePreviewDialog(model: AppViewModel, onRestored: () -> Unit) {
    val snapshot = model.restorePreview ?: return
    val preview = BackupJsonCodec.preview(snapshot)
    ConfirmDialog("Review backup", "Created ${displayDate(preview.createdAtMillis, model)}. Replaces data on this device.", "Replace",
        { model.restorePreview = null }, { model.perform("Backup restored", { model.restorePreview = null; model.reloadProfileSettings(); onRestored() }) { model.backups.restore(snapshot) } }, model.busy,
        content = {
            snapshot.profile?.let { HelpText("Includes your profile and settings.") }
            Text("${preview.expenseCount} expenses · ${preview.friendCount} friends · ${preview.splitCount} splits")
            Text("${preview.groupCount} groups · ${preview.eventCount} shared updates")
            Text(if (preview.identityIncluded) "Includes your identity and group keys." else "This backup has no identity key.", color = Muted)
        })
}

private fun passphraseTitle(isChanging: Boolean): String = if (isChanging) "Change passphrase" else "Set passphrase"

private fun passphraseMessage(next: String?): String {
    val lead: String = if (next == AUTO_NEXT) "Automatic backup needs a passphrase. Set one to turn it on. " else ""
    return lead + "Use at least $MIN_PASSPHRASE_LENGTH characters. It is stored encrypted on this device and unlocks every backup you make. Keep a copy somewhere safe."
}

private fun exportBackup(model: AppViewModel, context: Context, secret: CharArray, create: ActivityResultLauncher<String>) {
    model.perform(onDone = { model.pendingBackup?.let { create.launch(BACKUP_FILE_NAME) } }) {
        model.pendingBackup?.fill(0)
        val bytes: ByteArray = model.backups.export(secret)
        val folder: Uri? = model.backupDestination?.let(Uri::parse)
        if (folder == null) { model.pendingBackup = bytes; return@perform }
        try {
            writeBackupToFolder(context, folder, bytes)
            BackupStatusStore.clearFingerprint(context)
            model.message = "Encrypted backup saved"
        } finally { bytes.fill(0) }
    }
}

private fun formatBackupTime(timestamp: Long, model: AppViewModel): String =
    DateTimeFormatter.ofPattern(BACKUP_TIME_PATTERN, Locale.getDefault()).withZone(model.zone).format(Instant.ofEpochMilli(timestamp))

/** Decrypts the chosen file with [secret] and stages it for review; the secret is wiped afterwards. */
internal fun restoreBackup(model: AppViewModel, context: Context, uri: Uri?, secret: CharArray) {
    model.perform {
        try {
            val snapshot = withContext(Dispatchers.IO) {
                val encrypted = context.contentResolver.openInputStream(uri ?: error("Choose a backup file."))?.use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = input.read(buffer); if (count < 0) break
                        require(output.size().toLong() + count <= EncryptedBackup.MAX_FILE_BYTES) { "Backup file is too large." }
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                } ?: error("Could not open this file.")
                val plain = try { EncryptedBackup.decrypt(encrypted, secret) } finally { encrypted.fill(0) }
                try { BackupJsonCodec.decode(plain) } finally { plain.fill(0) }
            }
            model.restorePreview = snapshot
        } finally { secret.fill('\u0000') }
    }
}

private fun persistFolderAccess(context: Context, folder: Uri): String {
    val flags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    context.contentResolver.takePersistableUriPermission(folder, flags)
    return folder.toString()
}

private fun folderLabel(destination: String?): String {
    if (destination == null) return NO_DESTINATION_LABEL
    return Uri.parse(destination).lastPathSegment?.substringAfter(':')?.takeIf { it.isNotBlank() } ?: SELECTED_FOLDER_LABEL
}
