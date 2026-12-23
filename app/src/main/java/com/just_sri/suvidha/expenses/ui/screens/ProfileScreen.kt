package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.ui.graphics.ImageBitmap
import com.just_sri.suvidha.expenses.ui.components.failureText
import com.just_sri.suvidha.expenses.ui.components.CountedTextField
import com.just_sri.suvidha.expenses.ui.components.SheetButtons
import com.just_sri.suvidha.expenses.ui.components.AppSheet
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.just_sri.suvidha.expenses.ui.components.HelpText
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.BuildConfig
import com.just_sri.suvidha.expenses.R
import com.just_sri.suvidha.expenses.domain.InviteLink
import com.just_sri.suvidha.expenses.domain.NameLimits
import com.just_sri.suvidha.expenses.identity.UsernameService
import com.just_sri.suvidha.expenses.ui.AppViewModel
import com.just_sri.suvidha.expenses.ui.components.ConfirmDialog
import com.just_sri.suvidha.expenses.ui.components.EmptyState
import com.just_sri.suvidha.expenses.ui.components.IconTile
import com.just_sri.suvidha.expenses.ui.components.InputField
import com.just_sri.suvidha.expenses.ui.components.LedgerRow
import com.just_sri.suvidha.expenses.ui.components.PageColumn
import com.just_sri.suvidha.expenses.ui.components.PageHeader
import com.just_sri.suvidha.expenses.ui.components.PageList
import com.just_sri.suvidha.expenses.ui.components.Panel
import com.just_sri.suvidha.expenses.ui.components.QrCodeDialog
import com.just_sri.suvidha.expenses.ui.components.SearchField
import com.just_sri.suvidha.expenses.ui.components.SectionHeading
import com.just_sri.suvidha.expenses.ui.components.Segments
import com.just_sri.suvidha.expenses.ui.theme.Danger
import com.just_sri.suvidha.expenses.ui.theme.LocalSuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.Muted
import com.just_sri.suvidha.expenses.ui.theme.SuvidhaColors
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor
import com.just_sri.suvidha.expenses.ui.theme.supportedCurrencies
import com.just_sri.suvidha.expenses.ui.theme.timezoneIds
import com.just_sri.suvidha.expenses.ui.theme.timezoneOption
import kotlinx.coroutines.launch

@Composable
internal fun ProfileScreen(model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    var isEditingProfile: Boolean by rememberSaveable { mutableStateOf(false) }
    var showQr: Boolean by rememberSaveable { mutableStateOf(false) }
    var showLogoutDialog by rememberSaveable { mutableStateOf(false) }
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    val mintBg: Color = colors.mint
    val greenTint: Color = colors.green
    val dangerBg: Color = colors.danger.copy(alpha = 0.12f)
    val dangerTint: Color = colors.danger
    val context: Context = LocalContext.current
    val publicId: String? = model.publicId
    val passActions: IdentityPassActions = IdentityPassActions(
        onEdit = { isEditingProfile = true },
        onAvatar = { navigate("profile-photo") },
        onShowQr = { showQr = true },
        onCopyId = { copyPublicId(context, it); model.message = "Public ID copied" }
    )
    PageColumn {
        PageHeader("You") {
            ProfileHeaderActions(onEdit = { isEditingProfile = true }, onShare = { showQr = true }, canShare = publicId != null)
        }
        PageList {
            item { IdentityPassCard(IdentityPass(model.profileName, model.username, publicId, model.avatarPhoto, model.avatarThemeIndex), passActions) }
            item { PreferencesSection(model, navigate, onTheme = { navigate("theme") }, onSpendLimit = { navigate("spend-limit") }) }
            item { SectionHeading("Advanced") }
            item { Panel {
                LedgerRow(
                    title = "Show left groups",
                    subtitle = if (model.showLeftGroups) "Shown in Groups and Home" else "Hidden from Groups and Home",
                    leading = { IconTile(painterResource(R.drawable.ic_friends)) },
                    trailing = {
                        Switch(
                            checked = model.showLeftGroups,
                            onCheckedChange = { model.updateShowLeftGroups(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onGreen,
                                checkedTrackColor = colors.green,
                                uncheckedThumbColor = colors.cardSurface,
                                uncheckedTrackColor = colors.borderLight,
                                uncheckedBorderColor = Color.Transparent,
                                checkedBorderColor = Color.Transparent
                            )
                        )
                    },
                    divider = true
                )
                LedgerRow(
                    title = "Relay servers",
                    subtitle = if (model.relaysCustomized) "Custom · ${model.relays.size} relays" else "Default · ${model.relays.size} relays",
                    onClick = { navigate("relays") },
                )
            } }
            item { SectionHeading("About") }
            item {
                AboutPanel(onVersionClick = { model.message = it })
            }
            item { SectionHeading("Data & privacy", "Always local") }
            item { Panel {
                LedgerRow(
                    title = "Encrypted backup",
                    subtitle = "Export private copy or restore data",
                    leading = { IconTile(Icons.Outlined.Shield) },
                    onClick = { navigate("backup") },
                    divider = true
                )
                LedgerRow(
                    title = "Archive",
                    subtitle = "View archived conversations and groups",
                    leading = { IconTile(Icons.Outlined.Archive, mintBg, greenTint) },
                    onClick = { navigate("archived-groups") },
                    divider = true
                )
                LedgerRow(
                    title = "Log out",
                    subtitle = "Clear local session on this device",
                    titleColor = Danger,
                    leading = { IconTile(Icons.AutoMirrored.Outlined.Logout, dangerBg, dangerTint) },
                    onClick = { showLogoutDialog = true }
                )
            } }
        }
    }
    if (isEditingProfile) {
        EditProfileSheet(
            name = model.profileName,
            username = model.username,
            onDismiss = { isEditingProfile = false },
            checkAvailability = { value: String -> model.checkUsername(value) },
            onSave = { newName: String, newUsername: String? ->
                newUsername?.let { model.claimUsername(it) }
                model.updateProfileName(newName)
                isEditingProfile = false
                model.message = "Profile saved"
            }
        )
    }
    if (showLogoutDialog) {
        ConfirmDialog(
            title = "Log out?",
            message = "This removes your identity, friends, groups and expenses from this device. Make an encrypted backup first if you want them back.",
            confirm = "Log out",
            onDismiss = { showLogoutDialog = false },
            onConfirm = { showLogoutDialog = false; model.logout { navigate("landing") } },
            busy = model.busy
        )
    }
    if (showQr && publicId != null) {
        PublicIdQrDialog(
            name = model.profileName,
            publicId = publicId,
            photo = model.avatarPhoto,
            onDismiss = { showQr = false },
            onCopied = {
                showQr = false
                model.message = "Public ID copied"
            }
        )
    }
}

/** Display name and username in one form; Save changes claims a changed username, then saves the name. */
@Composable
private fun EditProfileSheet(
    name: String,
    username: String?,
    onDismiss: () -> Unit,
    checkAvailability: suspend (String) -> UsernameService.Availability,
    onSave: suspend (String, String?) -> Unit
): Unit {
    var draftName: String by rememberSaveable(name) { mutableStateOf(name) }
    var hasNameError: Boolean by rememberSaveable { mutableStateOf(false) }
    var isSaving: Boolean by remember { mutableStateOf(false) }
    val usernameDraft: UsernameDraft = rememberUsernameDraft(username, checkAvailability)
    val scope: CoroutineScope = rememberCoroutineScope()
    val save: () -> Unit = save@{
        if (draftName.isBlank()) { hasNameError = true; return@save }
        isSaving = true
        scope.launch {
            try { onSave(draftName, usernameDraft.changedValue) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) { usernameDraft.saveError = failureText(failure, "Could not save username") }
            finally { isSaving = false }
        }
    }
    AppSheet("Edit profile", onDismiss, busy = isSaving, actions = {
        SheetButtons("Save changes", save, onDismiss, isSaving, isConfirmEnabled = usernameDraft.canSave)
    }) {
        CountedTextField(draftName, { draftName = it; hasNameError = false }, "Display name", NameLimits.PERSON_NAME,
            status = if (hasNameError) "Enter a display name" else null, isError = hasNameError)
        UsernameField(usernameDraft, onDone = save)
    }
}

/** Shared by Profile and Home so the QR share and copy behaviour stays identical. */
@Composable
internal fun PublicIdQrDialog(
    name: String,
    publicId: String,
    onDismiss: () -> Unit,
    onCopied: () -> Unit,
    photo: ImageBitmap? = null
): Unit {
    val context: Context = LocalContext.current
    QrCodeDialog(
        name = name,
        publicId = publicId,
        photo = photo,
        onDismiss = onDismiss,
        onShare = {
            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, InviteLink.shareText(publicId, name))
            }, "Share invite link"))
        },
        onCopy = {
            copyPublicId(context, publicId)
            onCopied()
        }
    )
}

internal fun formatVersionNotice(releaseVersion: String, versionCode: String): String {
    return "Suvidha v$releaseVersion ($versionCode) · Up to date"
}

@Composable
private fun AboutPanel(onVersionClick: (String) -> Unit) {
    val versionCode: String = BuildConfig.VERSION_CODE.toString()
    val releaseVersion: String = BuildConfig.VERSION_NAME
    val versionNotice: String = formatVersionNotice(releaseVersion, versionCode)
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    Panel {
        LedgerRow(
            title = "Version number",
            onClick = { onVersionClick(versionNotice) },
            leading = { IconTile(Icons.Outlined.Info, colors.mint, colors.green) },
            trailing = {
                Text(versionCode, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Normal)
            },
            divider = true
        )
        LedgerRow(
            title = "Release version",
            onClick = { onVersionClick(versionNotice) },
            leading = { IconTile(Icons.Outlined.CheckCircle) },
            trailing = {
                Text(releaseVersion, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Normal)
            }
        )
    }
}

@Composable
internal fun CurrencyScreen(model: AppViewModel, back: () -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    val visible = supportedCurrencies.filter { (symbol, label) -> label.contains(search, true) || currencyCodeFor(symbol).contains(search, true) }
    PageColumn {
        PageHeader("Currency", back)
        PageList {
            item { SearchField(search, { search = it }, "Search currencies") }
            item { HelpText("For personal expenses and new groups.") }
            item { Panel {
                visible.forEachIndexed { index, (symbol, label) ->
                    LedgerRow(label, currencyCodeFor(symbol), onClick = { model.updateCurrency(symbol); back() }, trailing = {
                        RadioButton(symbol == model.currency, { model.updateCurrency(symbol); back() })
                    }, divider = index < visible.lastIndex)
                }
            } }
        }
    }
}

@Composable
internal fun TimezoneScreen(model: AppViewModel, back: () -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    val visible = remember(search) { timezoneIds.filter { it.replace('_', ' ').contains(search.trim(), true) } }
    PageColumn {
        PageHeader("Time zone", back)
        PageList {
            item { SearchField(search, { search = it }, "Search cities or time zones") }
            item { Panel { LedgerRow("Automatic", "Use your device time zone", onClick = { model.updateTimezone("AUTO"); back() }, trailing = { RadioButton(model.timezone == "AUTO", { model.updateTimezone("AUTO"); back() }) }) } }
            itemsIndexed(visible, key = { _, zone -> zone }) { _, zone ->
                val option = timezoneOption(zone)
                Panel { LedgerRow(option.city, "${option.continent} · ${option.offsetString}", onClick = { model.updateTimezone(zone); back() }, trailing = { RadioButton(model.timezone == zone, { model.updateTimezone(zone); back() }) }) }
            }
            if (visible.isEmpty()) item { EmptyState("No time zones found", "Try another city or region.") }
        }
    }
}

@Composable
internal fun CategoriesScreen(model: AppViewModel, back: () -> Unit) {
    var editing by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var replacement by remember { mutableStateOf("") }
    var removing by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var isIncomeTab: Boolean by rememberSaveable { mutableStateOf(false) }
    val all: List<String> = model.categories + model.incomeCategories
    fun valid(value: String, old: String? = null, report: (String) -> Unit = { error = it }): Boolean {
        if (value.isBlank()) { report("Enter a category name."); return false }
        if (value.contains('|') || all.any { it != old && it.equals(value.trim(), true) }) { report("Choose a unique category name without |."); return false }
        return true
    }
    fun save(isIncome: Boolean, value: List<String>) = if (isIncome) model.updateIncomeCategories(value) else model.updateCategories(value)
    fun listFor(isIncome: Boolean): List<String> = if (isIncome) model.incomeCategories else model.categories
    PageColumn {
        PageHeader("Categories", back)
        PageList {
            item { Segments(listOf("Spend", "Earn"), if (isIncomeTab) "Earn" else "Spend", { isIncomeTab = it == "Earn" }) }
            item { CategoryAddRow(if (isIncomeTab) "New earn category" else "New spend category") { name: String ->
                valid(name, report = { model.message = it }).also { ok: Boolean -> if (ok) save(isIncomeTab, listFor(isIncomeTab) + name.trim()) }
            } }
            item { CategoryList(listFor(isIncomeTab), { editing = isIncomeTab to it; replacement = it; error = null }, { removing = isIncomeTab to it }) }
        }
    }
    editing?.let { (isIncome, old) -> ConfirmDialog("Edit category", "Past records keep their original category.", "Save", { editing = null }, {
        if (valid(replacement, old)) { save(isIncome, listFor(isIncome).map { if (it == old) replacement.trim() else it }); editing = null }
    }, error = error, content = { InputField(replacement, { replacement = it.take(30); error = null }) }) }
    removing?.let { (isIncome, old) -> ConfirmDialog("Remove category?", "Past records keep their category.", "Remove", { removing = null }, {
        save(isIncome, listFor(isIncome).filterNot { it == old }); removing = null
    }) }
}

@Composable
private fun CategoryAddRow(placeholder: String, onAdd: (String) -> Boolean) {
    var name by rememberSaveable(placeholder) { mutableStateOf("") }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        InputField(name, { name = it.take(30) }, placeholder, modifier = Modifier.weight(1f))
        TextButton({ if (onAdd(name)) name = "" }) { Text("Add") }
    }
}

@Composable
private fun CategoryList(categories: List<String>, onEdit: (String) -> Unit, onRemove: (String) -> Unit) {
    if (categories.isEmpty()) { HelpText("No categories yet."); return }
    Panel { categories.forEachIndexed { i: Int, category: String ->
        val isFixed: Boolean = category == "Other"
        LedgerRow(category, if (isFixed) "Default category" else null, divider = i < categories.lastIndex,
            onClick = if (!isFixed) {{ onEdit(category) }} else null,
            trailing = if (!isFixed) {{ TextButton({ onRemove(category) }) { Text("Remove", color = Danger, fontSize = 12.sp) } }} else null)
    } }
}
