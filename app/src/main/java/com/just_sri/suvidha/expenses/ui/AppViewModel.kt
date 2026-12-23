package com.just_sri.suvidha.expenses.ui

import com.just_sri.suvidha.expenses.domain.ProfilePhoto
import com.just_sri.suvidha.expenses.identity.ProfilePhotoService
import com.just_sri.suvidha.expenses.data.PeerPhotoStore
import com.just_sri.suvidha.expenses.ui.components.failureText
import com.just_sri.suvidha.expenses.domain.DirectChatEntry
import com.just_sri.suvidha.expenses.domain.DirectChatProjection
import android.app.Application
import android.content.Context
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.just_sri.suvidha.expenses.*
import com.just_sri.suvidha.expenses.backup.AppBackupSnapshot
import com.just_sri.suvidha.expenses.backup.AutoBackupPassphraseStore
import com.just_sri.suvidha.expenses.backup.AutoBackupScheduler
import com.just_sri.suvidha.expenses.backup.BackupFrequency
import com.just_sri.suvidha.expenses.backup.BackupService
import com.just_sri.suvidha.expenses.backup.BackupStatusStore
import com.just_sri.suvidha.expenses.data.Expense
import com.just_sri.suvidha.expenses.data.ExpenseDatabase
import com.just_sri.suvidha.expenses.data.ExpenseRepository
import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.Friend
import com.just_sri.suvidha.expenses.data.RelaySettings
import com.just_sri.suvidha.expenses.data.RoomDirectChatRepository
import com.just_sri.suvidha.expenses.data.RoomFriendRepository
import com.just_sri.suvidha.expenses.service.DirectChatRuleInput
import com.just_sri.suvidha.expenses.service.DirectChatService
import com.just_sri.suvidha.expenses.data.SpendLimitStore
import com.just_sri.suvidha.expenses.domain.SpendLimitConfig
import com.just_sri.suvidha.expenses.data.SharedGroupEntity
import com.just_sri.suvidha.expenses.data.SharedGroupMemberEntity
import com.just_sri.suvidha.expenses.data.SharedGroupRepository
import com.just_sri.suvidha.expenses.data.SharedLedgerEventRecord
import com.just_sri.suvidha.expenses.data.SharedMemberFriendLinkEntity
import com.just_sri.suvidha.expenses.data.SplitTransaction
import com.just_sri.suvidha.expenses.data.computeFriendGroupTransactions
import com.just_sri.suvidha.expenses.data.defaultExpenseCategories
import com.just_sri.suvidha.expenses.data.isIncomeCategory
import com.just_sri.suvidha.expenses.constants.defaultIncomeCategories
import com.just_sri.suvidha.expenses.domain.InviteLink
import com.just_sri.suvidha.expenses.domain.NameLimits
import com.just_sri.suvidha.expenses.domain.Nip05
import com.just_sri.suvidha.expenses.domain.SharedExpenseDraft
import com.just_sri.suvidha.expenses.domain.SharedLedgerCodec
import com.just_sri.suvidha.expenses.domain.SharedLedgerProjection
import com.just_sri.suvidha.expenses.domain.SharedSplitMoney
import com.just_sri.suvidha.expenses.domain.projectSharedLedger
import com.just_sri.suvidha.expenses.engine.ActionResult
import com.just_sri.suvidha.expenses.engine.ExecutionResult
import com.just_sri.suvidha.expenses.engine.ValidationResult
import com.just_sri.suvidha.expenses.engine.requireSuccess
import com.just_sri.suvidha.expenses.identity.UsernameService
import com.just_sri.suvidha.expenses.notification.NotificationService
import com.just_sri.suvidha.expenses.service.FriendIdentityResolver
import com.just_sri.suvidha.expenses.service.FriendRuleInput
import com.just_sri.suvidha.expenses.service.FriendService
import com.just_sri.suvidha.expenses.service.GroupMembershipService
import com.just_sri.suvidha.expenses.service.GroupRuleInput
import com.just_sri.suvidha.expenses.sync.PeerSplitService
import com.just_sri.suvidha.expenses.sync.PeerSplitSyncScheduler
import com.just_sri.suvidha.expenses.ui.theme.ColorStyle
import com.just_sri.suvidha.expenses.ui.theme.ThemePreference
import com.just_sri.suvidha.expenses.ui.theme.currencyCodeFor
import com.just_sri.suvidha.expenses.ui.theme.currencySymbol
import java.time.ZoneId
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import com.just_sri.suvidha.expenses.data.ProfileAvatarStore
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val DEFAULT_CURRENCY_SYMBOL: String = "₹"
private const val DEFAULT_TIMEZONE_ID: String = "AUTO"

private const val SAVED_ON_PHONE: String = "Saved on your phone"

internal class AppViewModel(app: Application, val database: ExpenseDatabase) : AndroidViewModel(app) {
    val repository = ExpenseRepository(database)
    val groups = SharedGroupRepository(database)
    val peers = PeerSplitService(app, database)
    val backups = BackupService(app, database, peers)
    val usernames = UsernameService(app, peers.identityStore, peers.relay)
    private val membership by lazy { GroupMembershipService(app, database, groups, peers, peers.relay) }
    private val friendService: FriendService by lazy {
        FriendService(app.assets.open("friends.yaml").bufferedReader().use { it.readText() }, RoomFriendRepository(database),
            FriendIdentityResolver(usernames::resolve, Nip05::resolve, usernames::pin))
    }
    private val directChatService: DirectChatService by lazy {
        DirectChatService(app.assets.open("direct_chat.yaml").bufferedReader().use { it.readText() }, RoomDirectChatRepository(database))
    }
    private val prefs = app.getSharedPreferences("expense_settings", Context.MODE_PRIVATE)
    private val relaySettings = RelaySettings(app)
    private val spendLimitStore = SpendLimitStore(prefs)
    private val upiIdStore: com.just_sri.suvidha.expenses.data.UpiIdStore = com.just_sri.suvidha.expenses.data.UpiIdStore(prefs)
    private val exchangeRateClient: com.just_sri.suvidha.expenses.data.ExchangeRateClient = com.just_sri.suvidha.expenses.data.ExchangeRateClient(prefs)
    /** Last good daily rates, or null before the first successful download. Never blocks anything. */
    var exchangeRates by mutableStateOf<com.just_sri.suvidha.expenses.domain.ExchangeRates?>(exchangeRateClient.cached()); private set
    private val avatarStore: ProfileAvatarStore = ProfileAvatarStore(app, prefs)
    var avatarPhoto: ImageBitmap? by mutableStateOf(avatarStore.loadPhoto()); private set
    var avatarThemeIndex: Int by mutableStateOf(avatarStore.loadThemeIndex()); private set
    private val peerPhotoStore: PeerPhotoStore = PeerPhotoStore(app)
    private val profilePhotos: ProfilePhotoService = ProfilePhotoService(app, peers.identityStore, peers.relay, avatarStore, peerPhotoStore)
    /** Settings switch: share your profile photo publicly with your @username. On by default. */
    var isPhotoShared: Boolean by mutableStateOf(profilePhotos.isSharing()); private set
    /** Small public photos of other people, keyed by public key. */
    var peerPhotos: Map<String, ImageBitmap> by mutableStateOf(peerPhotoStore.loadAllSmall()); private set
    var spendLimit: SpendLimitConfig by mutableStateOf(spendLimitStore.load()); private set
    var relays: List<String> by mutableStateOf(relaySettings.urls()); private set
    var relaysCustomized: Boolean by mutableStateOf(relaySettings.isCustom()); private set
    var currency by mutableStateOf(prefs.getString("currency", "₹") ?: "₹"); private set
    var timezone by mutableStateOf(prefs.getString("timezone_id", "AUTO") ?: "AUTO"); private set
    var profileName by mutableStateOf(prefs.getString("profile_name", "") ?: ""); private set
    var incomeCategories by mutableStateOf(loadIncomeCategories()); private set
    var categories by mutableStateOf(loadSpendCategories()); private set
    var groupInvitationsEnabled: Boolean by mutableStateOf(prefs.getBoolean("group_invitations_enabled", false)); private set
    var showLeftGroups: Boolean by mutableStateOf(prefs.getBoolean("show_left_groups", true)); private set
    /** Runs before the style is read below, so the 1.0.5 look shows on the first launch after updating. */
    private val isRedesignStyleApplied: Boolean = applyRedesignStyleOnce()
    var themePreference: ThemePreference by mutableStateOf(ThemePreference.from(prefs.getString("theme_preference", ThemePreference.LIGHT.name))); private set
    var colorStyle: ColorStyle by mutableStateOf(ColorStyle.from(prefs.getString("color_style", null))); private set
    /** Lives in noBackupFilesDir so Android Auto Backup cannot restore it after a reinstall without the identity key. */
    private val onboardingMarker: File = File(app.noBackupFilesDir, "onboarding-complete.v1")
    var isOnboardingComplete: Boolean by mutableStateOf(onboardingMarker.exists()); private set
    var autoBackupEnabled: Boolean by mutableStateOf(prefs.getBoolean("backup_auto_enabled", false)); private set
    var backupFrequency: BackupFrequency by mutableStateOf(BackupFrequency.from(prefs.getString("backup_frequency", null))); private set
    var backupDestination: String? by mutableStateOf(prefs.getString("backup_destination_uri", null)); private set
    var lastBackupMillis: Long? by mutableStateOf(BackupStatusStore.lastCompletedMillis(app)); private set
    private val passphraseStore: AutoBackupPassphraseStore = AutoBackupPassphraseStore(app)
    var hasRecoveryPassphrase: Boolean by mutableStateOf(passphraseStore.exists()); private set
    var pendingBackup: ByteArray? = null
    var restorePreview by mutableStateOf<AppBackupSnapshot?>(null)
    override fun onCleared() { pendingBackup?.fill(0); pendingBackup = null; restorePreview = null; super.onCleared() }
    var publicId by mutableStateOf<String?>(null); private set
    /** Set when an invite link is opened; the Add friend screen consumes it. */
    var invitePrefill by mutableStateOf<InviteLink.Invite?>(null)
    /** Set when a searched @username is opened; the Friend profile screen shows it until it is added. */
    var profileCandidate by mutableStateOf<InviteLink.Invite?>(null)
    var username by mutableStateOf<String?>(usernames.current()); private set
    var busy by mutableStateOf(false); private set
    private var messageText: String? by mutableStateOf(null)
    /** True while [message] reports a failure, so the toast is red whatever its wording. */
    var isMessageFailure: Boolean by mutableStateOf(false); private set
    /** A toast to show once; setting it directly shows a success. Use [showFailure] for failures. */
    var message: String?
        get() = messageText
        set(value) { isMessageFailure = false; messageText = value }
    fun showFailure(failure: Exception, fallback: String): Unit {
        messageText = failureText(failure, fallback)
        isMessageFailure = true
    }
    val zone: ZoneId get() = if (timezone == "AUTO") ZoneId.systemDefault() else runCatching { ZoneId.of(timezone) }.getOrDefault(ZoneId.systemDefault())
    private val refreshService = com.just_sri.suvidha.expenses.service.RefreshService(app, database, peers)

    init {
        refreshIdentity()
        reconcileBackupSettings()
        viewModelScope.launch { PeerSplitSyncScheduler.ensurePeriodic(app) }
    }
    /**
     * After a reinstall, Android Auto Backup can restore preferences while the passphrase file and the
     * folder permission are gone. Drop settings that cannot work without them instead of showing them as on.
     */
    private fun reconcileBackupSettings() {
        if (!hasRecoveryPassphrase && autoBackupEnabled) {
            autoBackupEnabled = false
            prefs.edit().putBoolean("backup_auto_enabled", false).apply()
            AutoBackupScheduler.disable(getApplication())
        }
        val destination: String = backupDestination ?: return
        val granted: Boolean = getApplication<Application>().contentResolver.persistedUriPermissions
            .any { it.uri.toString() == destination && it.isWritePermission }
        if (!granted) {
            backupDestination = null
            prefs.edit().remove("backup_destination_uri").apply()
        }
    }
    fun refreshIdentity() { viewModelScope.launch { try { publicId = peers.publicId() } catch (e: Exception) { showFailure(e, "Could not open your identity.") } } }
    fun updateCurrency(value: String) { currency = value; prefs.edit().putString("currency", value).apply() }
    fun updateTimezone(value: String) { timezone = value; prefs.edit().putString("timezone_id", value).apply() }
    fun updateColorStyle(value: ColorStyle) {
        colorStyle = value
        prefs.edit().putString("color_style", value.name).apply()
    }
    /** The Pop redesign moves everyone once to Pop in light mode; anything chosen in Settings afterwards is kept. */
    private fun applyRedesignStyleOnce(): Boolean {
        if (prefs.getBoolean(KEY_REDESIGN_STYLE_APPLIED, false)) return false
        prefs.edit().putString("color_style", ColorStyle.POP.name).putString("theme_preference", ThemePreference.LIGHT.name)
            .putBoolean(KEY_REDESIGN_STYLE_APPLIED, true).apply()
        return true
    }
    fun updateThemePreference(value: ThemePreference) {
        themePreference = value
        prefs.edit().putString("theme_preference", value.name).apply()
    }
    /** "Saved", unless the alert banner is already going to say what was saved. */
    val savedMessage: String? get() = "Saved".takeUnless {
        com.just_sri.suvidha.expenses.notification.AlertStore.isEnabled(getApplication(), com.just_sri.suvidha.expenses.notification.AlertChannel.TRANSACTIONS)
    }
    /** Lists something you just did under Notifications and shows the banner for it. */
    fun noteAlert(title: String, detail: String, destination: String, mark: com.just_sri.suvidha.expenses.notification.AlertMark = com.just_sri.suvidha.expenses.notification.AlertMark.SPLIT, category: String = "") {
        val context: Application = getApplication()
        val channel = com.just_sri.suvidha.expenses.notification.AlertChannel.TRANSACTIONS
        if (com.just_sri.suvidha.expenses.notification.AlertStore.isEnabled(context, channel))
            com.just_sri.suvidha.expenses.notification.AlertStore.record(context, channel, title, detail, destination, mark, category)
    }
    fun updateSpendLimit(value: SpendLimitConfig) { spendLimit = value; spendLimitStore.save(value) }
    /** What is left of the chosen period's limit, for the banner that follows a new expense. */
    suspend fun limitSummary(): String {
        val limit: Double = spendLimit.amountFor(spendLimit.period)
        if (!spendLimit.isEnabled || limit <= 0.0) return SAVED_ON_PHONE
        val expenses: List<Expense> = convertExpenses(database.expenses().getAll(), currencyCodeFor(currency), exchangeRates)
        val left: Double = limit - com.just_sri.suvidha.expenses.domain.spentInPeriod(expenses, spendLimit.period, java.time.LocalDate.now(zone), zone, incomeCategories)
        val symbol: String = currencySymbol(currency)
        return if (left >= 0.0) "$symbol${com.just_sri.suvidha.expenses.ui.theme.money(left)} left of $symbol${com.just_sri.suvidha.expenses.ui.theme.money(limit)}"
        else "$symbol${com.just_sri.suvidha.expenses.ui.theme.money(-left)} over limit"
    }
    /** Notifies once per period when spending first reaches the warning threshold, and once more when it passes the limit. */
    suspend fun checkSpendAlerts() {
        val code: String = currencyCodeFor(currency)
        val expenses: List<Expense> = convertExpenses(database.expenses().getAll(), code, exchangeRates)
        val today: java.time.LocalDate = java.time.LocalDate.now(zone)
        com.just_sri.suvidha.expenses.domain.SpendPeriod.entries.forEach { period -> alertIfNew(period, com.just_sri.suvidha.expenses.domain.spentInPeriod(expenses, period, today, zone, incomeCategories), today) }
    }
    private fun alertIfNew(period: com.just_sri.suvidha.expenses.domain.SpendPeriod, spent: Double, today: java.time.LocalDate) {
        val limit: Double = spendLimit.amountFor(period)
        val level: com.just_sri.suvidha.expenses.domain.SpendAlertLevel = com.just_sri.suvidha.expenses.domain.spendAlertLevel(spent, limit, spendLimit)
        val key: String = "spend_alert_${period.name}_${com.just_sri.suvidha.expenses.domain.periodSpan(period, today).start}"
        if (level.ordinal <= prefs.getInt(key, 0)) return
        prefs.edit().putInt(key, level.ordinal).apply()
        val symbol: String = currencySymbol(currency)
        val percent: Int = (spent / limit * 100).toInt()
        val isPassed: Boolean = level == com.just_sri.suvidha.expenses.domain.SpendAlertLevel.EXCEEDED
        val title: String = if (isPassed) "${period.label} limit passed" else "$percent% of ${period.label.lowercase()} limit used"
        val amounts: String = "Spent $symbol${com.just_sri.suvidha.expenses.ui.theme.money(spent)}"
        val whole: String = "$symbol${com.just_sri.suvidha.expenses.ui.theme.money(limit)}"
        val detail: String = if (isPassed) "$amounts of $whole ($percent%)" else "$amounts · $symbol${com.just_sri.suvidha.expenses.ui.theme.money(limit - spent)} left of $whole"
        com.just_sri.suvidha.expenses.notification.NotificationService.showTransactionNotification(getApplication(), title, detail, destination = "expenses", mark = com.just_sri.suvidha.expenses.notification.AlertMark.LIMIT)
    }
    fun updateShowLeftGroups(value: Boolean) { showLeftGroups = value; prefs.edit().putBoolean("show_left_groups", value).apply() }
    /** Entries hidden on this phone only. The hiding counts only while an entry waits for an answer or is declined, so it can never hide money. */
    var hiddenEntryIds: Set<String> by mutableStateOf(prefs.getStringSet("hidden_entry_ids", emptySet()).orEmpty().toSet()); private set
    fun hideEntry(id: String) { hiddenEntryIds = hiddenEntryIds + id; prefs.edit().putStringSet("hidden_entry_ids", hiddenEntryIds).apply(); message = "Hidden on this phone" }
    var archivedGroupIds: Set<String> by mutableStateOf(prefs.getStringSet("archived_group_ids", emptySet()).orEmpty().toSet()); private set
    fun archiveGroups(ids: Set<String>) { archivedGroupIds = archivedGroupIds + ids; persistArchivedGroups() }
    fun unarchiveGroups(ids: Set<String>) { archivedGroupIds = archivedGroupIds - ids; persistArchivedGroups() }
    private fun persistArchivedGroups() { prefs.edit().putStringSet("archived_group_ids", archivedGroupIds).apply() }
    var archivedFriendIds: Set<String> by mutableStateOf(prefs.getStringSet("archived_friend_ids", emptySet()).orEmpty().toSet()); private set
    fun archiveFriends(ids: Set<String>) { archivedFriendIds = archivedFriendIds + ids; persistArchivedFriends() }
    fun unarchiveFriends(ids: Set<String>) { archivedFriendIds = archivedFriendIds - ids; persistArchivedFriends() }
    private fun persistArchivedFriends() { prefs.edit().putStringSet("archived_friend_ids", archivedFriendIds).apply() }
    fun updateAvatarPhoto(uri: Uri) = perform("Profile photo updated") { avatarPhoto = avatarStore.savePhoto(uri); publishPhotoSoon() }
    fun updatePhotoShared(isEnabled: Boolean) {
        profilePhotos.setSharing(isEnabled)
        isPhotoShared = isEnabled
        viewModelScope.launch { runCatching { profilePhotos.publishIfDue() } }
    }
    /** Small photo of [key] from the cache; null shows initials. */
    fun peerPhoto(key: String?): ImageBitmap? = key?.let { peerPhotos[it] }
    /** Fetches small photos of [keys] when the cache is a few hours old. */
    fun refreshPeerPhotos(keys: List<String>) = viewModelScope.launch {
        if (runCatching { profilePhotos.refreshSmallIfDue(keys) }.getOrDefault(false)) peerPhotos = peerPhotoStore.loadAllSmall()
    }
    /** Fetches the small photo of one person now, e.g. a stranger found by @username. */
    fun loadPeerPhoto(key: String) = viewModelScope.launch {
        runCatching { profilePhotos.fetch(listOf(key), ProfilePhoto.Size.SMALL) }
        peerPhotos = peerPhotoStore.loadAllSmall()
    }
    fun cachedLargePhoto(key: String): ImageBitmap? = peerPhotoStore.load(key, ProfilePhoto.Size.LARGE) ?: peerPhoto(key)
    /** Fetches the large photo of [key]; returns the best photo available afterwards. */
    suspend fun fetchLargePhoto(key: String): ImageBitmap? {
        runCatching { profilePhotos.fetch(listOf(key), ProfilePhoto.Size.LARGE) }
        return cachedLargePhoto(key)
    }
    private fun publishPhotoSoon() {
        profilePhotos.markChanged()
        viewModelScope.launch { runCatching { profilePhotos.publishIfDue() } }
    }
    fun updateAvatarTheme(index: Int) {
        if (avatarPhoto != null) publishPhotoSoon()
        avatarStore.clearPhoto()
        avatarStore.saveThemeIndex(index)
        avatarPhoto = null
        avatarThemeIndex = index
    }
    fun updateProfileName(value: String) { profileName = value.trim().take(NameLimits.PERSON_NAME); prefs.edit().putString("profile_name", profileName).apply() }
    fun updateCategories(value: List<String>) {
        categories = (value.map { it.trim() }.filter { it.isNotBlank() && it != "Other" } + "Other").distinct()
        prefs.edit().putString("categories", categories.joinToString("|")).apply()
    }
    fun updateIncomeCategories(value: List<String>) {
        incomeCategories = value.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        prefs.edit().putString("income_categories", incomeCategories.joinToString("|")).apply()
    }
    private fun storedList(key: String): List<String>? = prefs.getString(key, null)?.split("|")?.filter { it.isNotBlank() }
    /** Before income had its own list, Salary and Earn sat among spend categories; they count as income now. */
    private fun loadIncomeCategories(): List<String> = storedList("income_categories") ?: defaultIncomeCategories
    private fun loadSpendCategories(): List<String> {
        val income: List<String> = loadIncomeCategories()
        return (storedList("categories") ?: defaultExpenseCategories).filterNot { isIncomeCategory(it, income) }
    }
    /** Returns an error message, or null on success. */
    fun addRelay(input: String): String? = relaySettings.add(input).also { refreshRelays() }
    fun removeRelay(url: String): String? = relaySettings.remove(url).also { refreshRelays() }
    fun resetRelays() { relaySettings.reset(); refreshRelays() }
    suspend fun probeRelay(url: String): Long? = peers.relay.probe(url)
    private fun refreshRelays() { relays = relaySettings.urls(); relaysCustomized = relaySettings.isCustom() }
    fun toggleGroupInvitations(enabled: Boolean): Unit {
        if (enabled) {
            groupInvitationsEnabled = true
            prefs.edit().putBoolean("group_invitations_enabled", true).apply()
            perform {
                try {
                    val result: ExecutionResult.Success = runRule("invitation_enabled", GroupRuleInput(actorMemberId = peers.publicId()))
                    message = (result.actionOutcomes["generate_fresh_mls_keypackage"] as? ActionResult.Success)?.message
                } catch (failure: Exception) {
                    groupInvitationsEnabled = false
                    prefs.edit().putBoolean("group_invitations_enabled", false).apply()
                    throw failure
                }
            }
        } else {
            groupInvitationsEnabled = false
            prefs.edit().putBoolean("group_invitations_enabled", false).apply()
            perform { runRule("invitation_disabled", GroupRuleInput(actorMemberId = peers.publicId())) }
            message = "Group invitations disabled"
        }
    }

    // Friend workflows go through friends.yaml, including identity lookup from Search.
    suspend fun searchFriend(query: String): String {
        val result: ExecutionResult.Success = runFriendRule("search_friend", FriendRuleInput(identity = query))
        return (result.actionOutcomes.getValue("resolve_friend_identity") as ActionResult.Success).message.orEmpty()
    }

    suspend fun addFriend(name: String, identity: String = "", groupId: String = "", memberId: String = ""): String {
        val result: ExecutionResult.Success = runFriendRule("add_friend", FriendRuleInput(name = name, identity = identity, groupId = groupId, memberId = memberId))
        return (result.actionOutcomes.getValue("persist_friend_with_identity") as ActionResult.Success).message.orEmpty()
    }

    /** A friend's UPI ID saved on this device for paying them back, or null. */
    fun upiIdFor(friendId: String): String? = upiIdStore.load(friendId)

    fun saveUpiId(friendId: String, upiId: String): Unit = upiIdStore.save(friendId, upiId)

    suspend fun renameFriend(friendId: String, name: String): Unit {
        runFriendRule("rename_friend", FriendRuleInput(friendId = friendId, name = name))
    }

    suspend fun removeFriend(friendId: String): Unit {
        runFriendRule("remove_friend", FriendRuleInput(friendId = friendId))
    }

    suspend fun linkGroupMember(groupId: String, memberId: String, friendId: String): Unit {
        runFriendRule("link_group_member", FriendRuleInput(friendId = friendId, groupId = groupId, memberId = memberId))
    }

    suspend fun canSearchFriend(query: String): Boolean =
        friendService.canExecuteRule("search_friend", FriendRuleInput(identity = query), "") is ValidationResult.Allowed

    private suspend fun runFriendRule(ruleId: String, input: FriendRuleInput): ExecutionResult.Success =
        friendService.executeRule(ruleId, input, if (ruleId == "add_friend" || ruleId == "link_group_member") peers.publicId() else "").requireSuccess()

    // 1-to-1 chat writes go through direct_chat.yaml; sync delivers them to the friend afterwards.
    fun sendDirectMessage(friendId: String, text: String) = performDirectChat("send_direct_message", DirectChatRuleInput(friendId = friendId, text = text))

    /** Keeps the open chat live (new messages, receipts, queued sends) until the caller is cancelled. */
    suspend fun watchDirectChat(): Unit = peers.watchDirectChat()

    /** Marks the friend's messages as read here; their phone gets a read receipt at the next send. */
    fun markDirectChatSeen(friendId: String) = performDirectChat("mark_direct_chat_seen", DirectChatRuleInput(friendId = friendId))

    /** Edits your text message; [messageId] is the original entry, never an earlier edit. */
    fun editDirectMessage(friendId: String, messageId: String, text: String) =
        performDirectChat("edit_direct_message", DirectChatRuleInput(friendId = friendId, text = text, messageId = messageId))

    /** Deletes your message for both of you; a deleted split stops counting toward the balance. */
    fun deleteDirectMessage(friendId: String, messageId: String) = performDirectChat("delete_direct_message", DirectChatRuleInput(friendId = friendId, messageId = messageId))

    fun retryDirectMessage(friendId: String, messageId: String) = performDirectChat("retry_direct_message", DirectChatRuleInput(friendId = friendId, messageId = messageId))

    /** Returns false when the amount cannot be read in the current currency. */
    fun addDirectSplit(friendId: String, title: String, amountInput: String, isPaidBySelf: Boolean, shareMinor: Long? = null, onSent: () -> Unit = {}): Boolean {
        val code: String = currencyCodeFor(currency)
        val amountMinor: Long = SharedSplitMoney.parseMinor(amountInput, code) ?: return false
        performDirectChat("add_direct_split", DirectChatRuleInput(friendId, title, amountMinor, code, isPaidBySelf, shareMinor = shareMinor), onSent)
        return true
    }

    /** Tells the friend you paid. Your balance moves only once they approve. Returns false when the amount cannot be read. */
    fun requestDirectSettlement(friendId: String, title: String, amountInput: String): Boolean {
        val code: String = currencyCodeFor(currency)
        val amountMinor: Long = SharedSplitMoney.parseMinor(amountInput, code) ?: return false
        performDirectChat("request_direct_settlement", DirectChatRuleInput(friendId, title, amountMinor, code))
        return true
    }

    /** Answers a settlement or a split the friend sent; neither counts toward a balance until approved. */
    fun answerDirect(friendId: String, messageId: String, isApproved: Boolean) =
        performDirectChat("answer_direct_settlement", DirectChatRuleInput(friendId = friendId, messageId = messageId, isApproved = isApproved))

    private fun performDirectChat(ruleId: String, input: DirectChatRuleInput, onSent: () -> Unit = {}) = viewModelScope.launch {
        try {
            directChatService.executeRule(ruleId, input).requireSuccess()
            onSent()
            backgroundSync()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            showFailure(failure, "Could not send message")
        }
    }

    // Every group workflow goes through group_membership.yaml; the rules hold all permission checks.
    suspend fun leaveGroup(groupId: String): Unit {
        runRule("self_exit", groupContext(groupId))
    }

    suspend fun transferOwnership(groupId: String, newOwnerId: String): Unit {
        runRule("transfer_ownership", groupContext(groupId, targetMemberId = newOwnerId))
    }

    suspend fun closeGroup(groupId: String): Unit {
        runRule("close_group", groupContext(groupId))
    }

    suspend fun closeGroupBlocker(groupId: String): String? =
        (membership.canExecuteRule("close_group", groupContext(groupId)) as? ValidationResult.Denied)?.reason

    /** Why a split cannot be started in this group, or null when it can. Ignores the participant check, which needs a draft. */
    suspend fun splitBlocker(groupId: String): String? =
        (membership.canExecuteRule("add_split", groupContext(groupId)) as? ValidationResult.Denied)
            ?.takeUnless { it.condition == "split_participants_are_active_members" }?.reason

    suspend fun removeMember(groupId: String, memberId: String): Unit {
        runRule("admin_removal", groupContext(groupId, targetMemberId = memberId))
    }

    suspend fun inviteMember(groupId: String, memberId: String): String? {
        val result: ExecutionResult.Success = runRule("invite_member", groupContext(groupId, targetMemberId = memberId))
        return (result.actionOutcomes["mls_add_member"] as? ActionResult.Success)?.message
    }

    /** True when the friend's public ID is known and they have a valid, published invite key. */
    suspend fun canInvite(groupId: String, memberId: String): Boolean =
        membership.canExecuteRule("invite_member", groupContext(groupId, targetMemberId = memberId)) is ValidationResult.Allowed

    suspend fun createGroup(name: String, currencyCode: String): String {
        val context: GroupRuleInput = GroupRuleInput(actorMemberId = peers.publicId(), note = name, currencyCode = currencyCode)
        val result: ExecutionResult.Success = runRule("create_group", context)
        return (result.actionOutcomes["create_mls_group"] as ActionResult.Success).message.orEmpty()
    }

    suspend fun addSplit(groupId: String, draft: SharedExpenseDraft): Unit {
        runRule("add_split", groupContext(groupId, splitDraft = draft))
    }

    suspend fun recordPayment(groupId: String, debtUnitId: String, amountMinor: Long): Unit {
        runRule("record_payment", groupContext(groupId, debtUnitId = debtUnitId, amountMinor = amountMinor))
    }

    /** The debtor reports a payment; it settles only once the creditor approves it. */
    suspend fun claimPayment(groupId: String, debtUnitId: String, amountMinor: Long): Unit {
        runRule("claim_payment", groupContext(groupId, debtUnitId = debtUnitId, amountMinor = amountMinor))
    }

    suspend fun resolvePaymentClaim(groupId: String, claimEventId: String, isApproved: Boolean): Unit {
        runRule("resolve_payment_claim", groupContext(groupId, eventId = claimEventId).copy(isApproved = isApproved))
    }

    suspend fun answerSplit(groupId: String, debtUnitId: String, isApproved: Boolean): Unit {
        runRule("answer_split_approval", groupContext(groupId, debtUnitId = debtUnitId).copy(isApproved = isApproved))
    }

    suspend fun deleteDebt(groupId: String, debtUnitId: String): Unit {
        runRule("delete_debt", groupContext(groupId, debtUnitId = debtUnitId))
    }

    private suspend fun groupContext(
        groupId: String,
        targetMemberId: String? = null,
        note: String? = null,
        eventId: String = "",
        debtUnitId: String = "",
        splitDraft: SharedExpenseDraft? = null,
        amountMinor: Long = 0L,
    ): GroupRuleInput = GroupRuleInput(groupId = groupId, actorMemberId = peers.publicId(), targetMemberId = targetMemberId, note = note, eventId = eventId, debtUnitId = debtUnitId, splitDraft = splitDraft, amountMinor = amountMinor)

    private suspend fun runRule(ruleId: String, context: GroupRuleInput): ExecutionResult.Success =
        membership.executeRule(ruleId, context).requireSuccess()

    /** App-scoped actions keep running when a user opens another screen. */
    fun perform(success: String? = null, onDone: () -> Unit = {}, action: suspend () -> Unit) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try { action(); if (success != null) message = success; onDone() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: Exception) { showFailure(failure, "Could not complete this action. Try again.") }
            finally { busy = false }
        }
    }
    /** Re-reads profile settings after a restore replaced them in preferences. */
    fun reloadProfileSettings() {
        profileName = prefs.getString("profile_name", "") ?: ""
        currency = prefs.getString("currency", "₹") ?: "₹"
        timezone = prefs.getString("timezone_id", "AUTO") ?: "AUTO"
        incomeCategories = loadIncomeCategories()
        categories = loadSpendCategories()
        username = usernames.current()
    }
    fun completeOnboarding(): Unit {
        isOnboardingComplete = true
        onboardingMarker.parentFile?.mkdirs()
        onboardingMarker.createNewFile()
        refreshIdentity()
    }
    /** Saves the recovery passphrase encrypted on this device. It is used by Backup now and by automatic backups. */
    fun saveRecoveryPassphrase(passphrase: CharArray) {
        try { passphraseStore.save(passphrase) } finally { passphrase.fill('\u0000') }
        hasRecoveryPassphrase = true
    }
    /** Returns a fresh copy of the saved recovery passphrase, or null when none is set. The caller must wipe it. */
    fun loadRecoveryPassphrase(): CharArray? = passphraseStore.load()
    /** Schedules unattended backups into the saved folder. Requires a recovery passphrase. */
    fun enableAutoBackup() {
        if (!hasRecoveryPassphrase) { message = "Set a passphrase before turning on automatic backup."; return }
        autoBackupEnabled = true
        prefs.edit().putBoolean("backup_auto_enabled", true).apply()
        AutoBackupScheduler.enable(getApplication(), backupFrequency)
    }
    fun disableAutoBackup() {
        autoBackupEnabled = false
        prefs.edit().putBoolean("backup_auto_enabled", false).apply()
        AutoBackupScheduler.disable(getApplication())
    }
    fun updateBackupFrequency(value: BackupFrequency) {
        backupFrequency = value
        prefs.edit().putString("backup_frequency", value.name).apply()
        if (autoBackupEnabled) AutoBackupScheduler.enable(getApplication(), value)
    }
    fun updateBackupDestination(uri: String) { backupDestination = uri; prefs.edit().putString("backup_destination_uri", uri).apply() }
    /** Re-reads the last backup time, since the auto backup worker can finish while this screen is closed. */
    fun refreshLastBackup() { lastBackupMillis = BackupStatusStore.lastCompletedMillis(getApplication()) }
    fun logout(onDone: () -> Unit) = perform(onDone = onDone) {
        PeerSplitService.protocolMutex.withLock {
            withContext(Dispatchers.IO) {
                database.clearAllTables()
                peers.identityStore.clear()
                File(getApplication<Application>().noBackupFilesDir, "peersplit").deleteRecursively()
            }
        }
        usernames.forget()
        clearBackupState()
        clearAppSettings()
        prefs.edit().remove("profile_name").apply()
        avatarStore.clear()
        com.just_sri.suvidha.expenses.notification.AlertStore.clear(getApplication())
        profilePhotos.forget()
        peerPhotos = emptyMap()
        avatarPhoto = null
        avatarThemeIndex = 0
        onboardingMarker.delete()
        profileName = ""
        username = null
        publicId = null
        isOnboardingComplete = false
    }

    private fun clearAppSettings() {
        prefs.edit().remove("currency").remove("timezone_id").remove("categories").remove("income_categories").apply()
        currency = DEFAULT_CURRENCY_SYMBOL
        timezone = DEFAULT_TIMEZONE_ID
        categories = defaultExpenseCategories
        incomeCategories = defaultIncomeCategories
        resetRelays()
    }

    private fun clearBackupState() {
        AutoBackupScheduler.clearSettings(getApplication())
        BackupStatusStore.clear(getApplication())
        passphraseStore.clear()
        pendingBackup?.fill(0)
        pendingBackup = null
        restorePreview = null
        autoBackupEnabled = false
        backupFrequency = BackupFrequency.from(null)
        backupDestination = null
        lastBackupMillis = null
        hasRecoveryPassphrase = false
    }
    fun onResume() {
        viewModelScope.launch { PeerSplitSyncScheduler.request(getApplication()) }
        viewModelScope.launch { database.expenses().fillMissingCurrency(currencyCodeFor(currency)) }
        viewModelScope.launch { exchangeRates = exchangeRateClient.refreshIfStale(System.currentTimeMillis()) }
        viewModelScope.launch { runCatching { usernames.republishIfDue() } }
        viewModelScope.launch { runCatching { profilePhotos.publishIfDue() } }
    }
    suspend fun checkUsername(name: String): UsernameService.Availability = usernames.check(name)
    /** Claims the username and returns it as saved. Throws a user-readable error on failure. */
    suspend fun claimUsername(name: String): String = usernames.claim(name).also { username = it }
    fun sync() = viewModelScope.launch {
        refreshService.manualPullRefresh(
            setBusy = { busy = it },
            setMessage = { message = it },
            isBusy = { busy },
        )
    }
    fun renameGroup(groupId: String, name: String, onDone: () -> Unit = {}) = perform("Group renamed", onDone) {
        runRule("rename_group", groupContext(groupId, note = name))
    }
    fun sendChatMessage(groupId: String, text: String) = viewModelScope.launch {
        try {
            runRule("post_message", groupContext(groupId, note = text))
            backgroundSync()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            showFailure(failure, "Could not send message")
        }
    }
    fun cancelSplit(groupId: String, eventId: String, onDone: () -> Unit = {}) = perform("Split cancelled", onDone) {
        runRule("cancel_split", groupContext(groupId, eventId = eventId))
    }
    fun backgroundSync() = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        try { peers.syncIfIdle() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { /* Automatic work stays quiet; manual sync reports failures. */ }
    }
}

private const val KEY_REDESIGN_STYLE_APPLIED: String = "redesign_style_applied_v2"

internal data class AppData(
    val expenses: List<Expense> = emptyList(), val friends: List<Friend> = emptyList(),
    val splits: List<SplitTransaction> = emptyList(), val groups: List<SharedGroupEntity> = emptyList(),
    val members: List<SharedGroupMemberEntity> = emptyList(), val events: List<SharedLedgerEventRecord> = emptyList(),
    val links: List<SharedMemberFriendLinkEntity> = emptyList(), val ownId: String? = null,
    val directMessages: List<DirectMessageEntity> = emptyList(), val hiddenIds: Set<String> = emptySet(),
) {
    val groupTransactions by lazy { computeFriendGroupTransactions(groups, members, events, links, ownId) }
    /** Direct chat as shown: originals with their newest text, edits and deletes folded in. */
    val directEntries: List<DirectChatEntry> by lazy { DirectChatProjection.entries(directMessages) }
    /** Direct entries to show: one that waits for an answer or was declined stays out once hidden on this phone. */
    val shownDirectEntries: List<DirectChatEntry> by lazy { directEntries.filterNot { it.isUnapproved && it.original.id in hiddenIds } }
    /** Direct entries still in force (not deleted), with their current text. Balances and previews use these. */
    val activeDirectMessages: List<DirectMessageEntity> by lazy { directEntries.filter { !it.isDeleted }.map { it.visible } }
    fun label(id: String): String = if (id == ownId) "You" else links.find { it.memberId == id }?.let { link -> friends.find { it.id == link.friendId }?.name }
        ?: members.find { it.memberId == id }?.displayName?.takeUnless { it.startsWith("Nostr") } ?: "Member ${id.take(6)}"
    fun friendKey(id: String): String? = links.find { it.friendId == id }?.memberId
    /** True when the group has a roster but the current identity is not an active member of it (left, removed, or never joined as this identity). */
    fun hasLeft(groupId: String): Boolean = ownId != null && members.any { it.groupId == groupId } && !isActiveMember(groupId)
    fun isActiveMember(groupId: String): Boolean = members.any { it.groupId == groupId && it.memberId == ownId && it.isActive }
    fun projection(group: SharedGroupEntity): SharedLedgerProjection = projectSharedLedger(group.id,
        events.filter { it.groupId == group.id }.mapNotNull { runCatching { SharedLedgerCodec.toDomainEvent(it) }.getOrNull() },
        group.currencyCode, members.find { it.groupId == group.id && it.role == "owner" }?.memberId)
    /** Splits and payments other people sent that wait for this person's answer, across chats and the given groups. */
    fun approvalsWaiting(openGroups: List<SharedGroupEntity>): Int = shownDirectEntries.count(DirectChatProjection::canAnswer) +
        openGroups.sumOf { group: SharedGroupEntity -> projection(group).let { p -> p.pendingApprovals.count { it.debtorMemberId == ownId && it.eventId !in hiddenIds } + p.pendingClaims.count { it.creditorMemberId == ownId } } }
    fun balance(friendId: String, currencyCode: String, personalCurrencyCode: String): Double =
        groupTransactions[friendId].orEmpty().filter { !it.isSettled && it.currencyCode == currencyCode }.sumOf { it.remainingAmount } +
            directBalance(friendId, currencyCode)
    /** Positive when the friend owes you; each 1-to-1 split moves what the person who did not pay owes. */
    fun directBalance(friendId: String, currencyCode: String): Double = activeDirectMessages
        .filter { it.friendId == friendId && it.isSplit && it.currencyCode == currencyCode }
        .sumOf { split -> SharedSplitMoney.format(split.nonPayerShareMinor, currencyCode).toDouble() * if (split.isPaidBySelf) 1 else -1 }
}

/** Personal expenses in the chosen currency for display and totals. One with no usable rate keeps its own amount. */
internal fun convertExpenses(expenses: List<Expense>, toCode: String, rates: com.just_sri.suvidha.expenses.domain.ExchangeRates?): List<Expense> =
    expenses.map { expense: Expense ->
        val fromCode: String = expense.currencyCode.ifBlank { toCode }
        val amount: Double = com.just_sri.suvidha.expenses.domain.CurrencyConversion.convert(expense.amount, fromCode, toCode, rates) ?: return@map expense
        expense.copy(amount = amount)
    }

internal fun minorMoney(value: Long, code: String): String = com.just_sri.suvidha.expenses.domain.minorAmountText(value, code)
