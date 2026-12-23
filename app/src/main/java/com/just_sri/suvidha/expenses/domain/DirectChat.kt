package com.just_sri.suvidha.expenses.domain

internal sealed interface DirectChatPayload {
    data class Message(val text: String) : DirectChatPayload

    /** Replaces the text of the author's earlier message; [referenceRumorId] is the ORIGINAL message's rumor ID. */
    data class Edit(val referenceRumorId: String, val text: String) : DirectChatPayload

    /** Removes the author's earlier entry (a split is cancelled); [referenceRumorId] is the original's rumor ID. */
    data class Delete(val referenceRumorId: String) : DirectChatPayload

    /** "I paid you": the sender reports a payment. The balance moves only once the receiver approves. */
    data class Settlement(val title: String, val amountMinor: Long, val currencyCode: String) : DirectChatPayload

    /** The receiver's answer to a settlement; [referenceRumorId] is the settlement's rumor ID. */
    data class Answer(val referenceRumorId: String, val isApproved: Boolean) : DirectChatPayload

    data class Receipt(val level: String, val rumorIds: List<String>) : DirectChatPayload

    data class Split(
        val title: String,
        val amountMinor: Long,
        val currencyCode: String,
        val isPaidBySender: Boolean,
        /** True for a split the receiver must approve before it counts; false for the older kind that counts at once. */
        val needsApproval: Boolean = false,
        /** What the non-payer owes when it is not half; null means half. */
        val shareMinor: Long? = null,
    ) : DirectChatPayload {
        /** The sent share, or half rounded down, so both devices compute the same one. */
        val nonPayerShareMinor: Long get() = shareMinor ?: (amountMinor / 2)
    }
}

/**
 * Encodes direct chat entries as NIP-17 chat rumors. Messages are plain text; splits keep a readable
 * text body for other Nostr clients and carry their structured fields in one `suvidha` tag.
 */
internal object DirectChatWire {
    const val TAG_NAME: String = "suvidha"
    const val SPLIT_TYPE: String = "split"
    /** A split that waits for approval has its own tag type, so older versions read it as plain text instead of counting it. */
    const val ASK_TYPE: String = "ask"
    /** A split with its own share. Older versions read it as plain text instead of counting half. Always waits for approval. */
    const val SHARE_TYPE: String = "portion"
    const val RECEIPT_TYPE: String = "receipt"
    /** Receipts travel as their own rumor kind, not kind-14 chat, so older app versions ignore them instead of showing them as text. */
    const val RECEIPT_KIND: Int = 1414
    const val EDIT_TYPE: String = "edit"
    const val DELETE_TYPE: String = "delete"
    const val SETTLE_TYPE: String = "settle"
    const val APPROVE_TYPE: String = "approve"
    const val DECLINE_TYPE: String = "decline"
    /** Edits and deletes are their own rumor kind for the same reason as receipts: older versions must not show them as new text. */
    const val CHANGE_KIND: Int = 1415
    const val MAX_RECEIPT_IDS: Int = 100
    private val RUMOR_ID_PATTERN: Regex = Regex("[0-9a-f]{64}")
    private val RECEIPT_LEVELS: Set<String> = setOf("delivered", "read")
    const val MAX_MESSAGE_LENGTH: Int = 2000
    const val MAX_TITLE_LENGTH: Int = 100
    const val MAX_AMOUNT_MINOR: Long = 9_999_999_999L
    private const val SPLIT_TAG_SIZE: Int = 6
    private const val SHARE_TAG_SIZE: Int = 7
    private const val SETTLE_TAG_SIZE: Int = 5
    private const val PAID_BY_SENDER: String = "1"
    private const val PAID_BY_RECEIVER: String = "0"
    private val CURRENCY_PATTERN: Regex = Regex("[A-Z]{3}")

    fun isValidMessage(text: String): Boolean = text.trim().length in 1..MAX_MESSAGE_LENGTH

    fun isValidTitle(title: String): Boolean = title.trim().length in 1..MAX_TITLE_LENGTH

    fun isValidAmount(amountMinor: Long): Boolean = amountMinor in 1..MAX_AMOUNT_MINOR

    fun isValidCurrency(currencyCode: String): Boolean = CURRENCY_PATTERN.matches(currencyCode)

    fun content(payload: DirectChatPayload): String = when (payload) {
        is DirectChatPayload.Receipt -> ""
        is DirectChatPayload.Edit -> payload.text
        is DirectChatPayload.Delete, is DirectChatPayload.Answer -> ""
        is DirectChatPayload.Message -> payload.text
        is DirectChatPayload.Settlement -> "${payload.title} · ${payload.currencyCode} ${SharedSplitMoney.format(payload.amountMinor, payload.currencyCode)}"
        is DirectChatPayload.Split -> "${payload.title} · ${payload.currencyCode} ${SharedSplitMoney.format(payload.amountMinor, payload.currencyCode)}"
    }

    fun tags(payload: DirectChatPayload): List<Array<String>> = when (payload) {
        is DirectChatPayload.Receipt -> listOf(arrayOf(TAG_NAME, RECEIPT_TYPE, payload.level)) + payload.rumorIds.map { arrayOf("e", it) }
        is DirectChatPayload.Edit -> listOf(arrayOf(TAG_NAME, EDIT_TYPE, payload.referenceRumorId))
        is DirectChatPayload.Delete -> listOf(arrayOf(TAG_NAME, DELETE_TYPE, payload.referenceRumorId))
        is DirectChatPayload.Answer -> listOf(arrayOf(TAG_NAME, if (payload.isApproved) APPROVE_TYPE else DECLINE_TYPE, payload.referenceRumorId))
        is DirectChatPayload.Message -> emptyList()
        is DirectChatPayload.Settlement -> listOf(arrayOf(TAG_NAME, SETTLE_TYPE, payload.title, payload.amountMinor.toString(), payload.currencyCode))
        is DirectChatPayload.Split -> listOf(splitTag(payload))
    }

    fun decode(content: String, tags: Array<Array<String>>): DirectChatPayload? {
        val tag: Array<String>? = tags.firstOrNull { it.size >= 2 && it[0] == TAG_NAME && it[1] in setOf(SPLIT_TYPE, ASK_TYPE, SHARE_TYPE, SETTLE_TYPE) }
        return when {
            tag == null -> decodeMessage(content)
            tag[1] == SETTLE_TYPE -> decodeSettlement(tag)
            else -> decodeSplit(tag)
        }
    }

    /** Reads an edit or delete rumor; malformed changes are dropped. */
    fun decodeChange(content: String, tags: Array<Array<String>>): DirectChatPayload? {
        val tag: Array<String> = tags.firstOrNull { it.size >= 3 && it[0] == TAG_NAME && it[1] in setOf(EDIT_TYPE, DELETE_TYPE, APPROVE_TYPE, DECLINE_TYPE) } ?: return null
        val referenceRumorId: String = tag[2].takeIf { RUMOR_ID_PATTERN.matches(it) } ?: return null
        if (tag[1] == DELETE_TYPE) return DirectChatPayload.Delete(referenceRumorId)
        if (tag[1] != EDIT_TYPE) return DirectChatPayload.Answer(referenceRumorId, tag[1] == APPROVE_TYPE)
        return if (isValidMessage(content)) DirectChatPayload.Edit(referenceRumorId, content.trim()) else null
    }

    /** Reads a receipt rumor's tags; malformed receipts are dropped. */
    fun decodeReceipt(tags: Array<Array<String>>): DirectChatPayload.Receipt? {
        val level: String = tags.firstOrNull { it.size >= 3 && it[0] == TAG_NAME && it[1] == RECEIPT_TYPE }?.get(2) ?: return null
        val rumorIds: List<String> = tags.filter { it.size >= 2 && it[0] == "e" && RUMOR_ID_PATTERN.matches(it[1]) }.map { it[1] }.take(MAX_RECEIPT_IDS)
        return if (level in RECEIPT_LEVELS && rumorIds.isNotEmpty()) DirectChatPayload.Receipt(level, rumorIds) else null
    }

    private fun splitTag(split: DirectChatPayload.Split): Array<String> {
        val type: String = if (split.shareMinor != null) SHARE_TYPE else if (split.needsApproval) ASK_TYPE else SPLIT_TYPE
        val flag: String = if (split.isPaidBySender) PAID_BY_SENDER else PAID_BY_RECEIVER
        val tag: Array<String> = arrayOf(TAG_NAME, type, split.title, split.amountMinor.toString(), split.currencyCode, flag)
        return split.shareMinor?.let { tag + it.toString() } ?: tag
    }

    private fun decodeMessage(content: String): DirectChatPayload? =
        if (isValidMessage(content)) DirectChatPayload.Message(content.trim()) else null

    /** A settlement must still fit as an even split of twice its amount once it is approved. */
    private fun decodeSettlement(tag: Array<String>): DirectChatPayload? {
        if (tag.size != SETTLE_TAG_SIZE) return null
        val title: String = tag[2].trim()
        val amountMinor: Long = tag[3].toLongOrNull() ?: return null
        return if (isValidTitle(title) && amountMinor in 1..MAX_AMOUNT_MINOR / 2 && isValidCurrency(tag[4])) DirectChatPayload.Settlement(title, amountMinor, tag[4]) else null
    }

    private fun decodeSplit(tag: Array<String>): DirectChatPayload? {
        val hasShare: Boolean = tag[1] == SHARE_TYPE
        if (tag.size != if (hasShare) SHARE_TAG_SIZE else SPLIT_TAG_SIZE) return null
        val title: String = tag[2].trim()
        val amountMinor: Long = tag[3].toLongOrNull() ?: return null
        val flag: String = tag[5]
        val isValid: Boolean = isValidTitle(title) && isValidAmount(amountMinor) && isValidCurrency(tag[4]) && flag in setOf(PAID_BY_SENDER, PAID_BY_RECEIVER)
        val shareMinor: Long? = if (hasShare) tag[6].toLongOrNull()?.takeIf { it in 1..amountMinor } ?: return null else null
        return if (isValid) DirectChatPayload.Split(title, amountMinor, tag[4], flag == PAID_BY_SENDER, needsApproval = tag[1] != SPLIT_TYPE, shareMinor = shareMinor) else null
    }
}
