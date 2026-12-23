package com.just_sri.suvidha.expenses.service

import com.just_sri.suvidha.expenses.domain.SharedLedgerEvent
import com.just_sri.suvidha.expenses.identity.NostrIdentity
import com.just_sri.suvidha.expenses.sync.StagedSyncBatch
import com.vitorpamplona.marmot.client.MarmotManager

/** Per-run state shared by the actions of refresh.yaml; never shared between executions. */
internal data class RefreshRuleContext(
    val setBusy: ((Boolean) -> Unit)? = null,
    val setMessage: ((String) -> Unit)? = null,
    val isBusy: () -> Boolean = { false },
    val ruleMessage: String? = null,
    val ledgerEvent: SharedLedgerEvent? = null,
    val isNewEvent: Boolean = false,
    val ownPublicId: String = "",
) {
    var identity: NostrIdentity? = null
    var manager: MarmotManager? = null
    var stagedBatch: StagedSyncBatch? = null
    var formattedAmount: String = ""
}
