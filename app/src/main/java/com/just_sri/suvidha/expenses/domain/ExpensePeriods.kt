package com.just_sri.suvidha.expenses.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal data class PeriodSpan(val start: LocalDate, val endInclusive: LocalDate) {
    operator fun contains(date: LocalDate): Boolean = !date.isBefore(start) && !date.isAfter(endInclusive)
}

/** The calendar day of a timestamp, so lists and totals convert time zones the same way. */
internal fun expenseDay(timestamp: Long, zoneId: ZoneId): LocalDate =
    Instant.ofEpochMilli(timestamp).atZone(zoneId).toLocalDate()
