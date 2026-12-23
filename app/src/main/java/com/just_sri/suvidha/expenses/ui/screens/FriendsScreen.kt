package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.ui.components.HelpText
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.R
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.domain.InviteLink
import com.just_sri.suvidha.expenses.domain.NameLimits
import com.just_sri.suvidha.expenses.domain.Nip05
import com.just_sri.suvidha.expenses.domain.Username
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.InputField
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.PrimaryButton
import com.just_sri.suvidha.expenses.ui.components.SecondaryButton
import com.just_sri.suvidha.expenses.ui.components.Ui
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.Green

@Composable
internal fun AddFriendScreen(model: AppViewModel, back: () -> Unit) {
    val context: Context = LocalContext.current
    val prefill: InviteLink.Invite? = remember { model.invitePrefill.also { model.invitePrefill = null } }
    var name: String by rememberSaveable { mutableStateOf(prefill?.name.orEmpty()) }
    var publicId: String by rememberSaveable { mutableStateOf(prefill?.publicId.orEmpty()) }
    fun startScan(): Unit {
        launchQrScanner(
            context = context,
            onSuccess = { detectedId: String ->
                publicId = detectedId
                if (detectedId.length == 64) {
                    model.message = "Public ID detected"
                }
            },
            onError = { message: String ->
                model.message = message
            }
        )
    }
    PageColumn {
        PageHeader("Add friend", back)
        PageList {
            item {
                Panel {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        HelpText("Public ID is optional; needed to split. Use an invite link, @username or 64-character ID.")
                        InputField(
                            value = publicId,
                            onChange = {
                                val pasted: InviteLink.Invite? = InviteLink.parse(it)
                                if (pasted != null) {
                                    publicId = pasted.publicId
                                    if (name.isBlank()) name = pasted.name
                                } else publicId = it
                            },
                            placeholder = "Invite link, @username, or ID",
                            label = "Public ID or username (optional)",
                            labelTrailing = {
                                Surface(
                                    onClick = { startScan() },
                                    shape = CircleShape,
                                    color = Ui.Mint,
                                    border = BorderStroke(1.dp, BorderLight)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_home_qr),
                                            contentDescription = "Scan QR code",
                                            tint = Green,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text("Scan code", color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        )
                        InputField(name, { name = it.take(NameLimits.PERSON_NAME) }, "How you know them", "Name *")
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SecondaryButton("Cancel", back, Modifier.weight(1f), enabled = !model.busy)
                            PrimaryButton(if (model.busy) "Saving…" else "Add friend", {
                                val key = publicId.trim().lowercase()
                                when {
                                    name.isBlank() -> model.message = "Enter your friend’s name."
                                    key.isNotEmpty() && !isSupportedIdentity(key) -> model.message = "Enter a full 64-character public ID, an invite link, or a username (letters, numbers and _)."
                                    else -> model.perform("Friend added", back) { model.addFriend(name, key) }
                                }
                            }, Modifier.weight(1.15f), enabled = !model.busy)
                        }
                    }
                }
            }
        }
    }
}

private fun isSupportedIdentity(key: String): Boolean =
    Username.isValid(key) || Nip05.looksLikeAddress(key) || key.matches(Regex("[0-9a-f]{64}"))

private fun launchQrScanner(
    context: Context,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit
): Unit {
    try {
        val options: GmsBarcodeScannerOptions = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { barcode: Barcode ->
                val raw: String = barcode.rawValue ?: barcode.displayValue ?: ""
                val matched: String? = Regex("[0-9a-fA-F]{64}").find(raw)?.value?.lowercase()
                when {
                    matched != null -> onSuccess(matched)
                    raw.isNotBlank() -> onSuccess(raw.trim())
                }
            }
            .addOnFailureListener { e: Exception ->
                onError("Scan failed: ${e.localizedMessage ?: "Could not open scanner"}")
            }
    } catch (e: Exception) {
        onError("Scanner unavailable: ${e.localizedMessage ?: "Could not open scanner"}")
    }
}
