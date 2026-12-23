package com.just_sri.suvidha.expenses.ui.screens

import com.just_sri.suvidha.expenses.ui.components.InkHeroAmount
import com.just_sri.suvidha.expenses.ui.components.InkHeroColors
import com.just_sri.suvidha.expenses.ui.components.InkHeroCard
import com.just_sri.suvidha.expenses.ui.components.HelpText
import com.just_sri.suvidha.expenses.ui.minorMoney
import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreVert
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
import com.just_sri.suvidha.expenses.ui.AppData
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.EmptyState
import com.just_sri.suvidha.expenses.ui.components.InputField
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.PrimaryButton
import com.just_sri.suvidha.expenses.ui.components.SecondaryButton
import com.just_sri.suvidha.expenses.ui.components.Ui
import com.just_sri.suvidha.expenses.ui.components.displayDate
import com.just_sri.suvidha.expenses.ui.theme.BorderLight
import com.just_sri.suvidha.expenses.ui.theme.CardSurface
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Ink
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor
import com.just_sri.suvidha.expenses.ui.theme.currencySymbol
import com.just_sri.suvidha.expenses.ui.theme.money
import kotlin.math.abs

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

private const val DIRECT_SOURCE_ID: String = "direct"
private const val DIRECT_SOURCE_LABEL: String = "Direct chat"

/** A 1-to-1 split from the friend chat as a ledger row; it moves half of its total between you. */
private fun directSplitEntry(split: DirectMessageEntity, friendId: String, model: AppViewModel): FriendEntry = FriendEntry(
    key = "d:${split.id}",
    title = split.text,
    groupName = DIRECT_SOURCE_LABEL,
    dateText = displayDate(split.createdAtMillis, model),
    amount = "${if (split.isPaidBySelf) "+" else "−"}${minorMoney(split.nonPayerShareMinor, split.currencyCode)}",
    positive = split.isPaidBySelf,
    settled = false,
    date = split.createdAtMillis,
    route = "friend-chat/$friendId"
)

private data class FriendEntry(val key: String, val title: String, val groupName: String, val dateText: String, val amount: String,
    val positive: Boolean, val settled: Boolean, val date: Long, val route: String)

@Composable
internal fun FriendScreen(friend: Friend, data: AppData, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    val groupEntries = remember(data.groupTransactions, friend.id) { data.groupTransactions[friend.id].orEmpty() }
    val directSplits: List<DirectMessageEntity> = remember(data.activeDirectMessages, friend.id) {
        data.activeDirectMessages.filter { it.friendId == friend.id && it.isSplit }.sortedByDescending { it.createdAtMillis }
    }
    val groups = remember(groupEntries, directSplits) {
        (if (directSplits.isEmpty()) emptyList() else listOf(DIRECT_SOURCE_ID to DIRECT_SOURCE_LABEL)) + groupEntries.map { it.groupId to it.groupName }.distinct()
    }
    var selectedGroupIds by rememberSaveable(groups) { mutableStateOf(groups.map { it.first }.toSet()) }
    var filterMenuOpen by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val entries = remember(groupEntries, directSplits, selectedGroupIds) {
        val directEntries: List<FriendEntry> = if (DIRECT_SOURCE_ID in selectedGroupIds) directSplits.map { directSplitEntry(it, friend.id, model) } else emptyList()
        (directEntries + groupEntries.filter { selectedGroupIds.contains(it.groupId) }.map { txn ->
            val isPositive = txn.amount > 0
            val sign = if (isPositive) "+" else "−"
            val formatted = "$sign${currencySymbol(txn.currencyCode)} ${money(abs(txn.amount))}"
            FriendEntry(
                key = "g:${txn.debtUnitId}",
                title = txn.description,
                groupName = txn.groupName,
                dateText = displayDate(txn.occurredAtMillis, model),
                amount = formatted,
                positive = isPositive,
                settled = txn.isSettled,
                date = txn.occurredAtMillis,
                route = "group/${txn.groupId}"
            )
        }).sortedByDescending { it.date }
    }

    val isAllSelected = groups.isNotEmpty() && selectedGroupIds.size == groups.size
    val filterLabel = when {
        isAllSelected -> "All"
        selectedGroupIds.isEmpty() -> "None"
        selectedGroupIds.size == 1 -> groups.find { selectedGroupIds.contains(it.first) }?.second ?: "1 selected"
        else -> "${selectedGroupIds.size} selected"
    }

    PageColumn {
        PageHeader(friend.name, back) {
            Box {
                IconButton({ menu = true }) { Icon(Icons.Outlined.MoreVert, "Friend options") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Open chat") }, { menu = false; navigate("friend-chat/${friend.id}") })
                    DropdownMenuItem({ Text("View profile") }, { menu = false; navigate("friend-profile/${friend.id}") })
                    data.friendKey(friend.id)?.let { key -> DropdownMenuItem({ Text("Copy public ID") }, {
                        menu = false; (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Public ID", key)); model.message = "Public ID copied"
                    }) }
                }
            }
        }
        PageList {
            item {
                InkHeroCard { hero: InkHeroColors ->
                    val filteredTxns = groupEntries.filter { selectedGroupIds.contains(it.groupId) }
                    val isDirectSelected: Boolean = DIRECT_SOURCE_ID in selectedGroupIds
                    val codes = (filteredTxns.map { it.currencyCode } + (if (isDirectSelected) directSplits.map { it.currencyCode } else emptyList())).distinct().ifEmpty { listOf(currencyCodeFor(model.currency)) }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        codes.forEach { code ->
                            val net = filteredTxns.filter { !it.isSettled && it.currencyCode == code }.sumOf { it.remainingAmount } + (if (isDirectSelected) data.directBalance(friend.id, code) else 0.0)
                            val summary = when {
                                selectedGroupIds.isEmpty() && groups.isNotEmpty() -> "Select at least one to see a balance"
                                net > 0 -> "${friend.name} owes you"
                                net < 0 -> "You owe ${friend.name}"
                                else -> "All settled"
                            }
                            val scopeText = when {
                                isAllSelected -> ""
                                selectedGroupIds.isNotEmpty() -> "Filtered"
                                else -> "Nothing selected"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f, fill = false)) {
                                    Text(summary, color = hero.muted, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
                                    InkHeroAmount("${currencySymbol(code)}${money(abs(net))}", hero.text)
                                }
                                if (scopeText.isNotEmpty()) {
                                    Text(scopeText, color = hero.muted, fontSize = 11.sp, lineHeight = 17.sp)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Transactions", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("· ${entries.size}", color = Muted, fontSize = 12.sp)
                    }
                    if (groups.isNotEmpty()) {
                        Box {
                            Surface(
                                onClick = { filterMenuOpen = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BorderLight),
                                color = CardSurface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.FilterList, contentDescription = "Filter", tint = Muted, modifier = Modifier.size(15.dp))
                                    Text(filterLabel, color = Ink, fontSize = 12.sp, maxLines = 1)
                                    Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = Muted, modifier = Modifier.size(16.dp))
                                }
                            }

                            DropdownMenu(
                                expanded = filterMenuOpen,
                                onDismissRequest = { filterMenuOpen = false },
                                modifier = Modifier.widthIn(min = 220.dp, max = 290.dp).background(CardSurface)
                            ) {
                                Text(
                                    "Show transactions from",
                                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Ink
                                )
                                HorizontalDivider(color = BorderLight)
                                DropdownMenuItem(
                                    text = { Text("All", fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = {
                                        Checkbox(
                                            checked = isAllSelected,
                                            onCheckedChange = { checked ->
                                                selectedGroupIds = if (checked) groups.map { it.first }.toSet() else emptySet()
                                            }
                                        )
                                    },
                                    onClick = {
                                        selectedGroupIds = if (isAllSelected) emptySet() else groups.map { it.first }.toSet()
                                    }
                                )
                                HorizontalDivider(color = BorderLight)
                                groups.forEach { (groupId, groupTitle) ->
                                    val isChecked = selectedGroupIds.contains(groupId)
                                    DropdownMenuItem(
                                        text = { Text(groupTitle, fontSize = 13.sp) },
                                        leadingIcon = {
                                            Checkbox(
                                                checked = isChecked,
                                                onCheckedChange = { checked ->
                                                    selectedGroupIds = if (checked) selectedGroupIds + groupId else selectedGroupIds - groupId
                                                }
                                            )
                                        },
                                        onClick = {
                                            selectedGroupIds = if (isChecked) selectedGroupIds - groupId else selectedGroupIds + groupId
                                        }
                                    )
                                }
                                HorizontalDivider(color = BorderLight)
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${selectedGroupIds.size} of ${groups.size} selected", fontSize = 12.sp, color = Muted)
                                    TextButton(onClick = { filterMenuOpen = false }) {
                                        Text("Done", color = Green, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (entries.isEmpty()) {
                item {
                    val isNothingSelected: Boolean = selectedGroupIds.isEmpty() && groups.isNotEmpty()
                    val emptyTitle = if (isNothingSelected) "Nothing selected" else "No transactions yet"
                    val emptyDesc = if (isNothingSelected) "Choose direct chat or a group using the filter above." else "Splits with ${friend.name}, in direct chat or a group, show here."
                    EmptyState(emptyTitle, emptyDesc)
                }
            } else {
                item {
                    Panel {
                        Column {
                            entries.forEachIndexed { index, entry ->
                                if (index > 0) HorizontalDivider(color = BorderLight)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { navigate(entry.route) }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(entry.title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(entry.groupName, color = Muted, fontSize = 11.sp, lineHeight = 18.sp)
                                            Text("·", color = Muted, fontSize = 11.sp)
                                            Text(entry.dateText, color = Muted, fontSize = 11.sp, lineHeight = 18.sp)
                                        }
                                    }
                                    Text(
                                        entry.amount,
                                        color = if (entry.settled) Muted else if (entry.positive) Green else Danger,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 21.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
