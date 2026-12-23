package com.just_sri.suvidha.expenses.service

import com.just_sri.suvidha.expenses.domain.SharedExpenseDraft

internal data class GroupRuleInput(
    val groupId: String = "",
    val actorMemberId: String = "",
    val targetMemberId: String? = null,
    val note: String? = null,
    val eventId: String = "",
    val debtUnitId: String = "",
    val splitDraft: SharedExpenseDraft? = null,
    val amountMinor: Long = 0L,
    val isApproved: Boolean = false,
    val currencyCode: String = "",
)
