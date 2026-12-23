package com.just_sri.suvidha.expenses

import com.just_sri.suvidha.expenses.domain.Nip05
import org.junit.Assert.*
import org.junit.Test

class Nip05Test {
    private val id = "cd".repeat(32)

    @Test
    fun parsesNameAtDomain() {
        assertEquals(Nip05.Address("sri", "sri8397.github.io"), Nip05.parseAddress("Sri@Sri8397.github.io"))
        assertEquals(Nip05.Address("sri", "example.com"), Nip05.parseAddress("@sri@example.com"))
    }

    @Test
    fun bareDomainMeansUnderscoreName() {
        assertEquals(Nip05.Address("_", "example.com"), Nip05.parseAddress("example.com"))
    }

    @Test
    fun rejectsMalformedAddresses() {
        assertNull(Nip05.parseAddress(""))
        assertNull(Nip05.parseAddress("sri@"))
        assertNull(Nip05.parseAddress("sri@localhost"))
        assertNull(Nip05.parseAddress("sri@127.0.0.1"))
        assertNull(Nip05.parseAddress("sri@exa mple.com"))
        assertNull(Nip05.parseAddress("sri/../x@example.com"))
        assertNull(Nip05.parseAddress("sri@example.com/path"))
    }

    @Test
    fun looksLikeAddressNeedsAtSign() {
        assertTrue(Nip05.looksLikeAddress("sri@example.com"))
        assertFalse(Nip05.looksLikeAddress("example.com"))
        assertFalse(Nip05.looksLikeAddress(id))
    }

    @Test
    fun parsesResponseAndRejectsBadKeys() {
        assertEquals(id, Nip05.parseResponse("""{"names":{"sri":"${id.uppercase()}"}}""", "sri"))
        assertNull(Nip05.parseResponse("""{"names":{"sri":"nothex"}}""", "sri"))
        assertNull(Nip05.parseResponse("""{"names":{}}""", "sri"))
        assertNull(Nip05.parseResponse("""{"names":{"other":"$id"}}""", "sri"))
        assertNull(Nip05.parseResponse("not json", "sri"))
        assertNull(Nip05.parseResponse("""{"names":"x"}""", "sri"))
    }
}
