package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.runtime.collectAsState
import com.just_sri.suvidha.expenses.ui.components.Ui
import com.just_sri.suvidha.expenses.ui.components.SecondaryButton
import com.just_sri.suvidha.expenses.ui.components.AccentButton
import com.just_sri.suvidha.expenses.notification.AppAlert
import com.just_sri.suvidha.expenses.notification.AlertStore
import androidx.compose.material.icons.outlined.Notifications
import com.just_sri.suvidha.expenses.ui.components.InkHeroCard
import com.just_sri.suvidha.expenses.ui.components.InkHeroColors
import com.just_sri.suvidha.expenses.ui.components.InkHeroChip
import com.just_sri.suvidha.expenses.ui.components.ProfileScene
import com.just_sri.suvidha.expenses.constants.SheetHeight
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Schedule
import com.just_sri.suvidha.expenses.domain.SpendLimitConfig
import com.just_sri.suvidha.expenses.ui.theme.ThemePreference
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.BuildConfig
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
import com.just_sri.suvidha.expenses.ui.components.TabHeader
import androidx.compose.material.icons.outlined.Dns
import com.just_sri.suvidha.expenses.ui.components.AppSwitch

import com.just_sri.suvidha.expenses.ui.AppData
import java.time.Instant
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun ProfileScreen(data: AppData, model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    var isEditingProfile: Boolean by rememberSaveable { mutableStateOf(false) }
    var showQr: Boolean by rememberSaveable { mutableStateOf(false) }
    var isPassOpen: Boolean by rememberSaveable { mutableStateOf(false) }
    val context: Context = LocalContext.current
    val publicId: String? = model.publicId
    val passActions: IdentityPassActions = IdentityPassActions(
        onEdit = { isEditingProfile = true },
        onAvatar = { navigate("profile-photo") },
        onShowQr = { showQr = true },
        onCopyId = { copyPublicId(context, it); model.message = "Public ID copied" }
    )
    val passStats: PassStats = remember(data.friends.size, data.groups.size, data.groups, data.expenses, model.zone) { buildPassStats(data, model) }
    PageColumn {
        TabHeader("You")
        PageList {
            item { ProfileHero(model) { isPassOpen = true } }
            item { ProfileButtons(onEdit = { isEditingProfile = true }, onYourId = { isPassOpen = true }, canOpenId = publicId != null) }
            item { MoneySettings(model, navigate) }
            item { AppSettings(model, navigate) }
        }
    }
    if (isPassOpen) AppSheet("Your ID", { isPassOpen = false }, height = SheetHeight.LARGE) {
        IdentityPassCard(IdentityPass(model.profileName, model.username, publicId, model.avatarPhoto, model.avatarThemeIndex, passStats), passActions)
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

@Composable
private fun ProfileButtons(onEdit: () -> Unit, onYourId: () -> Unit, canOpenId: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AccentButton("Edit profile", onEdit, Modifier.weight(1f), shape = Ui.FieldRadius)
        SecondaryButton("Your ID", onYourId, Modifier.weight(1f), enabled = canOpenId)
    }
}

private fun buildPassStats(data: AppData, model: AppViewModel): PassStats {
    val earliestMillis: Long? = (data.expenses.map { it.date } + data.groups.map { it.createdAtMillis }).filter { it > 0L }.minOrNull()
    val joinedDate: LocalDate = earliestMillis?.let { Instant.ofEpochMilli(it).atZone(model.zone).toLocalDate() } ?: LocalDate.now(model.zone)
    return PassStats(
        friendsCount = data.friends.size,
        groupsCount = data.groups.size,
        joinedMonth = joinedDate.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
        joinedYear = joinedDate.year.toString()
    )
}

/** Who you are on this device. Tapping opens the full ID card with its QR code. */
@Composable
private fun ProfileHero(model: AppViewModel, onClick: () -> Unit) {
    InkHeroCard(Modifier.clickable(onClickLabel = "Show your ID card", onClick = onClick)) { hero: InkHeroColors ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FaceTile(model.profileName.ifBlank { "You" }, model.avatarPhoto)
            Column(Modifier.weight(1f)) {
                Text(model.profileName, color = hero.text, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(model.username?.let { "@$it · Local account" } ?: "Local account", color = hero.muted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        InkHeroChip(model.colorStyle.title, hero)
        ProfileScene(hero)
    }
}

@Composable
private fun MoneySettings(model: AppViewModel, navigate: (String) -> Unit) {
    val limit: SpendLimitConfig = model.spendLimit
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading("Money")
        Panel {
            SettingRow("${limit.period.label} limit", Icons.Outlined.AccountBalanceWallet, if (limit.isEnabled) formatAmount(model.currency, limit.amountFor(limit.period)) else "Off") { navigate("spend-limit") }
            SettingRow("Categories", Icons.Outlined.Category, "${model.categories.size}") { navigate("categories") }
            SettingRow("Currency", Icons.Outlined.Payments, currencyCodeFor(model.currency), hasDivider = false) { navigate("currency") }
        }
    }
}

@Composable
private fun AppSettings(model: AppViewModel, navigate: (String) -> Unit) {
    val isDark: Boolean = LocalSuvidhaColors.current.isDark
    val toggleDark: (Boolean) -> Unit = { model.updateThemePreference(if (it) ThemePreference.DARK else ThemePreference.LIGHT) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading("App")
        Panel {
            SettingRow("Notifications", Icons.Outlined.Notifications, unreadAlerts()) { navigate("notifications") }
            SettingRow("Color style", Icons.Outlined.BrightnessMedium, model.colorStyle.title) { navigate("theme") }
            LedgerRow("Dark mode", leading = { IconTile(Icons.Outlined.DarkMode, categoryTint("Dark mode"), onCategoryTint()) }, onClick = { toggleDark(!isDark) }, divider = true, trailing = { AppSwitch(isDark, toggleDark) })
            SettingRow("Backup", Icons.Outlined.Shield, "") { navigate("backup") }
            SettingRow("Advanced", Icons.Outlined.Tune, "", hasDivider = false) { navigate("advanced") }
        }
    }
}

/** Settings most people never need, and the tools. */
@Composable
internal fun AdvancedScreen(model: AppViewModel, navigate: (String) -> Unit, back: () -> Unit) {
    var showLogoutDialog: Boolean by rememberSaveable { mutableStateOf(false) }
    val colors: SuvidhaColors = LocalSuvidhaColors.current
    PageColumn {
        PageHeader("Advanced", back)
        PageList {
            item { Panel {
                SettingSwitchRow("Group invitations", if (model.groupInvitationsEnabled) "Friends can invite you" else "Friends can't invite you", Icons.Outlined.GroupAdd,
                    model.groupInvitationsEnabled, model::toggleGroupInvitations)
                SettingSwitchRow("Share profile photo", if (model.isPhotoShared) "Anyone with your @username sees it" else "Only on this device", Icons.Outlined.PhotoCamera,
                    model.isPhotoShared, model::updatePhotoShared)
                SettingSwitchRow("Show left groups", if (model.showLeftGroups) "Shown in Friends" else "Hidden from Friends", Icons.Outlined.Groups,
                    model.showLeftGroups, model::updateShowLeftGroups)
                SettingRow("Time zone", Icons.Outlined.Schedule, if (model.timezone == "AUTO") "Auto" else timezoneOption(model.timezone).city) { navigate("timezone") }
                SettingRow("Relay servers", Icons.Outlined.Dns, "${model.relays.size}") { navigate("relays") }
                SettingRow("Archive", Icons.Outlined.Archive, "", hasDivider = false) { navigate("archived-groups") }
            } }
            item { ToolsSection(navigate) }
            item { SectionHeading("About") }
            item { AboutPanel(onVersionClick = { model.message = it }) }
            item { Panel {
                LedgerRow("Log out", "Clear local session on this device", titleColor = Danger,
                    leading = { IconTile(Icons.AutoMirrored.Outlined.Logout, colors.danger.copy(alpha = 0.12f), colors.danger) }, onClick = { showLogoutDialog = true })
            } }
        }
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
}

/** A setting that opens its own page, with its current value on the right. */
@Composable
private fun SettingRow(title: String, icon: ImageVector, value: String, hasDivider: Boolean = true, onClick: () -> Unit) {
    LedgerRow(title, leading = { IconTile(icon, categoryTint(title), onCategoryTint()) }, onClick = onClick, divider = hasDivider, trailing = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp), tint = Muted)
        }
    })
}

@Composable
private fun SettingSwitchRow(title: String, detail: String, icon: ImageVector, isOn: Boolean, onChange: (Boolean) -> Unit) {
    LedgerRow(title, detail, leading = { IconTile(icon) }, onClick = { onChange(!isOn) }, divider = true, trailing = { AppSwitch(isOn, onChange) })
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
                    LedgerRow(label, currencyCodeFor(symbol), avatar = false, onClick = { model.updateCurrency(symbol); back() }, trailing = {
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
            item { Panel { LedgerRow("Automatic", "Use your device time zone", avatar = false, onClick = { model.updateTimezone("AUTO"); back() }, trailing = { RadioButton(model.timezone == "AUTO", { model.updateTimezone("AUTO"); back() }) }) } }
            itemsIndexed(visible, key = { _, zone -> zone }) { _, zone ->
                val option = timezoneOption(zone)
                Panel { LedgerRow(option.city, "${option.continent} · ${option.offsetString}", avatar = false, onClick = { model.updateTimezone(zone); back() }, trailing = { RadioButton(model.timezone == zone, { model.updateTimezone(zone); back() }) }) }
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
        LedgerRow(category, if (isFixed) "Default category" else null, avatar = false, divider = i < categories.lastIndex,
            onClick = if (!isFixed) {{ onEdit(category) }} else null,
            trailing = if (!isFixed) {{ TextButton({ onRemove(category) }) { Text("Remove", color = Danger, fontSize = 12.sp) } }} else null)
    } }
}

/** The number of unread alerts, or nothing when there are none. */
@Composable
private fun unreadAlerts(): String {
    val context: Context = LocalContext.current
    val alerts: List<AppAlert> by remember { AlertStore.alerts(context) }.collectAsState()
    return alerts.count { !it.isRead }.takeIf { it > 0 }?.toString().orEmpty()
}
