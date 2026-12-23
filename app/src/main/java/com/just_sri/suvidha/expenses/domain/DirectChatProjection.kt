package com.just_sri.suvidha.expenses.domain

import com.just_sri.suvidha.expenses.data.DirectMessageAction
import com.just_sri.suvidha.expenses.data.DirectMessageEntity
import com.just_sri.suvidha.expenses.data.DirectMessageKind

/** Where a settlement or split request stands with the person who has to approve it. */
internal enum class ApprovalStatus { PENDING, APPROVED, DECLINED }

/**
 * One message as the chat shows it: the original entry with its newest text.
 * [delivery] is the row whose ticks and retry apply: the latest change once there is one, otherwise the original.
 */
internal data class DirectChatEntry(
    val original: DirectMessageEntity,
    val text: String,
    val isEdited: Boolean,
    val isDeleted: Boolean,
    val delivery: DirectMessageEntity,
    /** Null unless this is a settlement or a split that waits for the other person's approval. */
    val approval: ApprovalStatus? = null,
) {
    val isOutgoing: Boolean get() = original.isOutgoing
    val isSplit: Boolean get() = original.kind == DirectMessageKind.SPLIT || original.kind == DirectMessageKind.SPLIT_REQUEST
    val isSettlement: Boolean get() = original.kind == DirectMessageKind.SETTLEMENT
    /** Still waiting for an answer, or declined: it has no effect on any balance. */
    val isUnapproved: Boolean get() = approval != null && approval != ApprovalStatus.APPROVED
    /** An approved settlement cannot be taken back: the other person has agreed the money moved. */
    val isLocked: Boolean get() = isSettlement && approval == ApprovalStatus.APPROVED
    /**
     * The original with its current text. Only approved entries reach the balance: an approved settlement reads as the even
     * split that moves it, an approved split request as the split it asks for. Pending and declined ones keep their own kind, which no balance reads.
     */
    val visible: DirectMessageEntity get() = when {
        approval != ApprovalStatus.APPROVED -> original.copy(text = text)
        isSettlement -> original.copy(kind = DirectMessageKind.SPLIT, text = text, amountMinor = settlementSplitTotalMinor(original.amountMinor))
        else -> original.copy(kind = DirectMessageKind.SPLIT, text = text)
    }
}

/**
 * Folds edit and delete rows onto the messages they point at. A change only counts when it comes from the original's author
 * (same friend and same direction); the newest edit wins (time, then ID, so every device agrees); any delete wins over edits;
 * splits can be deleted but never edited. A change whose original has not arrived yet stays hidden until it does.
 * A settlement or a split request is answered by the OTHER person: the first approve or decline wins, and an approved settlement cannot be deleted.
 * Until approved, neither reaches any balance; a declined one never does.
 */
internal object DirectChatProjection {
    /** How long after sending a text message its author may still edit it. */
    const val EDIT_WINDOW_MILLIS: Long = 24L * 60L * 60L * 1000L

    fun entries(rows: List<DirectMessageEntity>): List<DirectChatEntry> {
        val changesByOriginal: Map<String, List<DirectMessageEntity>> = rows.filter { it.isChange && it.referenceRumorId != null }.groupBy { it.referenceRumorId!! }
        return rows.filter { !it.isChange }.map { original -> project(original, authorChanges(original, changesByOriginal), answers(original, changesByOriginal)) }
    }

    /** Entries still in force: everything not deleted. Balances and previews use this. */
    fun active(rows: List<DirectMessageEntity>): List<DirectMessageEntity> = entries(rows).filter { !it.isDeleted }.map { it.visible }

    fun canEdit(entry: DirectChatEntry, nowMillis: Long): Boolean =
        entry.isOutgoing && entry.original.kind == DirectMessageKind.MESSAGE && !entry.isDeleted && nowMillis - entry.original.createdAtMillis <= EDIT_WINDOW_MILLIS

    fun canDelete(entry: DirectChatEntry): Boolean = entry.isOutgoing && !entry.isDeleted && !entry.isLocked

    /** Only the person who did not send the settlement can answer it, and only while it is open. */
    fun canAnswer(entry: DirectChatEntry): Boolean = !entry.isOutgoing && !entry.isDeleted && entry.approval == ApprovalStatus.PENDING

    private fun authorChanges(original: DirectMessageEntity, changesByOriginal: Map<String, List<DirectMessageEntity>>): List<DirectMessageEntity> {
        val rumorId: String = original.rumorId ?: return emptyList()
        return changesByOriginal[rumorId].orEmpty().filter { it.friendId == original.friendId && it.isOutgoing == original.isOutgoing }
    }

    private fun answers(original: DirectMessageEntity, changesByOriginal: Map<String, List<DirectMessageEntity>>): List<DirectMessageEntity> {
        val rumorId: String = original.rumorId?.takeIf { original.kind in APPROVAL_KINDS } ?: return emptyList()
        return changesByOriginal[rumorId].orEmpty().filter { it.friendId == original.friendId && it.isOutgoing != original.isOutgoing && it.action in ANSWER_ACTIONS }
    }

    private fun project(original: DirectMessageEntity, changes: List<DirectMessageEntity>, answers: List<DirectMessageEntity>): DirectChatEntry {
        val approval: ApprovalStatus? = if (original.kind in APPROVAL_KINDS) statusOf(answers) else null
        val isLocked: Boolean = original.kind == DirectMessageKind.SETTLEMENT && approval == ApprovalStatus.APPROVED
        val delete: DirectMessageEntity? = changes.filter { it.action == DirectMessageAction.DELETE && !isLocked }.minWithOrNull(VERSION_ORDER)
        val edits: List<DirectMessageEntity> = if (original.kind != DirectMessageKind.MESSAGE) emptyList() else changes.filter { it.action == DirectMessageAction.EDIT }
        val latestEdit: DirectMessageEntity? = edits.maxWithOrNull(VERSION_ORDER)
        val text: String = if (delete != null) "" else latestEdit?.text ?: original.text
        return DirectChatEntry(original, text, isEdited = latestEdit != null, isDeleted = delete != null, delivery = delete ?: latestEdit ?: original, approval = approval)
    }

    private fun statusOf(answers: List<DirectMessageEntity>): ApprovalStatus = when (answers.minWithOrNull(VERSION_ORDER)?.action) {
        DirectMessageAction.APPROVE -> ApprovalStatus.APPROVED
        DirectMessageAction.DECLINE -> ApprovalStatus.DECLINED
        else -> ApprovalStatus.PENDING
    }

    private val APPROVAL_KINDS: Set<String> = setOf(DirectMessageKind.SETTLEMENT, DirectMessageKind.SPLIT_REQUEST)

    private val ANSWER_ACTIONS: Set<String> = setOf(DirectMessageAction.APPROVE, DirectMessageAction.DECLINE)

    private val VERSION_ORDER: Comparator<DirectMessageEntity> = compareBy<DirectMessageEntity>({ it.createdAtMillis }, { it.id })
}
