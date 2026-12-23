package com.just_sri.suvidha.expenses.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.just_sri.suvidha.expenses.R
import com.just_sri.suvidha.expenses.backup.BACKUP_MIME_TYPE
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.HelpText
import com.just_sri.suvidha.expenses.ui.components.IconTile
import com.just_sri.suvidha.expenses.ui.components.InputField
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.PrimaryButton
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted

private const val NO_FILE_HINT: String = "From your phone or backup folder"
private const val FILE_SELECTED_HINT: String = "Backup file selected"
private const val ANY_FILE_TYPE: String = "application/*"

/** First launch on a new phone: pick the backup file, enter its passphrase, review, then replace. */
@Composable
internal fun RestoreFromBackupScreen(model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    val context: Context = LocalContext.current
    var source: Uri? by remember { mutableStateOf(null) }
    var passphrase: String by remember { mutableStateOf("") }
    val pickFile: ManagedActivityResultLauncher<Array<String>, Uri?> =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? -> if (uri != null) source = uri }
    val finish: () -> Unit = { model.completeOnboarding(); navigate("home") }
    PageColumn {
        PageHeader("Restore from backup", back)
        PageList {
            item { HelpText("Bring back your expenses, friends and groups.") }
            item { SectionHeading("1. Choose your backup file") }
            item { BackupFileRow(source) { pickFile.launch(arrayOf(BACKUP_MIME_TYPE, ANY_FILE_TYPE)) } }
            item { SectionHeading("2. Enter its passphrase") }
            item { PassphraseField(passphrase) { passphrase = it } }
            item {
                PrimaryButton("Restore data", {
                    val secret: CharArray = passphrase.toCharArray()
                    passphrase = ""
                    restoreBackup(model, context, source, secret)
                }, enabled = source != null && passphrase.isNotEmpty() && !model.busy)
            }
            item { TextButton(finish, Modifier.fillMaxWidth()) { Text("Start fresh instead", color = Ink, fontWeight = FontWeight.SemiBold) } }
        }
    }
    RestorePreviewDialog(model, finish)
}

@Composable
private fun BackupFileRow(source: Uri?, onPick: () -> Unit) {
    Panel {
        LedgerRow(
            title = if (source == null) "Select backup file" else "Change backup file",
            subtitle = fileHint(source),
            leading = { IconTile(if (source == null) Icons.Outlined.UploadFile else Icons.Outlined.CheckCircle) },
            onClick = onPick,
            trailing = { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp), tint = Muted) },
        )
    }
}

@Composable
private fun PassphraseField(passphrase: String, onChange: (String) -> Unit) {
    var isVisible: Boolean by remember { mutableStateOf(false) }
    InputField(
        passphrase, onChange, "Backup passphrase",
        keyboard = KeyboardOptions(keyboardType = KeyboardType.Password),
        transformation = if (isVisible) VisualTransformation.None else PasswordVisualTransformation(),
        trailing = {
            IconButton({ isVisible = !isVisible }) {
                Icon(
                    painterResource(if (isVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                    if (isVisible) "Hide passphrase" else "Show passphrase", Modifier.size(20.dp), tint = Muted,
                )
            }
        },
    )
}

private fun fileHint(source: Uri?): String {
    if (source == null) return NO_FILE_HINT
    return source.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: FILE_SELECTED_HINT
}
