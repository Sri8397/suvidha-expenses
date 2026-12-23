package com.just_sri.suvidha.expenses.notification

import org.junit.Assert.assertEquals
import org.junit.Test

class AlertStoreTest {
    private fun alert(id: Long): AppAlert = AppAlert(id, AlertChannel.TRANSACTIONS, "Title $id", "Detail", "home", id)

    @Test
    fun newestAlertComesFirstAndTheOldestIsDropped() {
        val inputAlerts: List<AppAlert> = (1L..MAX_ALERTS).map(::alert)
        val actualAlerts: List<AppAlert> = addAlert(inputAlerts, alert(99L))
        assertEquals(MAX_ALERTS, actualAlerts.size)
        assertEquals(99L, actualAlerts.first().id)
        assertEquals(MAX_ALERTS - 1L, actualAlerts.last().id)
    }

    @Test
    fun readingOneAlertLeavesTheOthersUnread() {
        val actualAlerts: List<AppAlert> = readAlerts(listOf(alert(1L), alert(2L)), 2L)
        assertEquals(listOf(false, true), actualAlerts.map { it.isRead })
    }

    @Test
    fun readingWithoutAnIdReadsEverything() {
        val actualAlerts: List<AppAlert> = readAlerts(listOf(alert(1L), alert(2L)))
        assertEquals(listOf(true, true), actualAlerts.map { it.isRead })
    }
}
