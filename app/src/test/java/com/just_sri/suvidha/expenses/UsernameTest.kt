package com.just_sri.suvidha.expenses

import com.just_sri.suvidha.expenses.domain.Username
import org.junit.Assert.*
import org.junit.Test

class UsernameTest {
    private val a = "aa".repeat(32)
    private val b = "bb".repeat(32)
    private val now = 1_800_000_000L

    private fun claim(pub: String, claimedAt: Long, name: String = "Rahul_1", createdAt: Long = claimedAt, canonical: String = "rahul_1", kind: Int = Username.KIND,
        tags: Array<Array<String>> = Username.tags("rahul_1"), content: String = Username.claimContent(name, claimedAt)) =
        Username.toClaim(pub, "id-$pub", kind, tags, content, createdAt, canonical, now)

    @Test
    fun acceptsOnlyLettersDigitsUnderscoreWithinLength() {
        assertTrue(Username.isValid("abc"))
        assertTrue(Username.isValid("@Rahul_99"))
        assertTrue(Username.isValid("a".repeat(20)))
        assertFalse(Username.isValid("a".repeat(21)))
        assertFalse(Username.isValid("ab"))
        assertFalse(Username.isValid("sri.agrawal"))
        assertFalse(Username.isValid("sri agrawal"))
        assertFalse(Username.isValid("sri-a"))
        assertFalse(Username.isValid("srí_a"))
        assertFalse(Username.isValid("sri@example.com"))
        assertFalse(Username.isValid("ab".repeat(32)))
    }

    @Test
    fun canonicalIsCaseInsensitive() {
        assertEquals("rahul_1", Username.canonical("  @RaHuL_1 "))
        assertNull(Username.canonical("no way"))
    }

    @Test
    fun validationMessagesMatchTheRule() {
        assertNotNull(Username.validationError("ab"))
        assertNotNull(Username.validationError("a".repeat(21)))
        assertNotNull(Username.validationError("a-b-c"))
        assertNull(Username.validationError("abc_123"))
    }

    @Test
    fun validClaimIsParsed() {
        val c = claim(a, now - 1000)!!
        assertEquals(a, c.pubKey)
        assertEquals("Rahul_1", c.display)
        assertEquals(now - 1000, c.claimedAt)
    }

    @Test
    fun rejectsWrongKindTagNameOrTimes() {
        assertNull(claim(a, now - 1000, kind = 1))
        assertNull(claim(a, now - 1000, tags = Username.tags("someone_else")))
        assertNull(claim(a, now - 1000, name = "Other_name"))
        assertNull(claim(a, now - 1000, content = Username.releaseContent()))
        assertNull(claim(a, now - 1000, content = "not json"))
        assertNull(claim(a, claimedAt = now + 100_000))
        assertNull(claim(a, claimedAt = now - 1000, createdAt = now - 2000))
        assertNull(claim(a, claimedAt = 0))
    }

    @Test
    fun earliestClaimWinsAndTiesGoToLowerKey() {
        val early = claim(b, now - 5000)!!
        val late = claim(a, now - 1000)!!
        assertEquals(b, Username.pickWinner(listOf(late, early))!!.pubKey)
        val tieA = claim(a, now - 1000)!!
        val tieB = claim(b, now - 1000)!!
        assertEquals(a, Username.pickWinner(listOf(tieB, tieA))!!.pubKey)
        assertNull(Username.pickWinner(emptyList()))
    }

    @Test
    fun republishingWithSameClaimedAtKeepsPriority() {
        val original = claim(a, claimedAt = now - 9000, createdAt = now - 9000)!!
        val refreshed = claim(a, claimedAt = now - 9000, createdAt = now - 10)!!
        val rival = claim(b, claimedAt = now - 5000)!!
        assertEquals(a, Username.pickWinner(listOf(rival, refreshed))!!.pubKey)
        assertEquals(original.claimedAt, refreshed.claimedAt)
    }

    @Test
    fun pinConflictOnlyWhenKeyChanges() {
        assertFalse(Username.pinConflict(null, a))
        assertFalse(Username.pinConflict(a, a))
        assertTrue(Username.pinConflict(a, b))
    }
}
