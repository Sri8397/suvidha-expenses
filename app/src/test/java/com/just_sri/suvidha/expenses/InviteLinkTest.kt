package com.just_sri.suvidha.expenses

import com.just_sri.suvidha.expenses.domain.InviteLink
import org.junit.Assert.*
import org.junit.Test

class InviteLinkTest {
    private val id = "ab".repeat(32)

    @Test
    fun buildThenParseRoundTripsIdAndName() {
        val link = InviteLink.build(id, "Sri & Co")
        assertTrue(link.startsWith("https://sri8397.github.io/invite/?id=$id"))
        assertEquals(InviteLink.Invite(id, "Sri & Co"), InviteLink.parse(link))
    }

    @Test
    fun parsesInstallReferrerQueryWithoutUrl() {
        assertEquals(InviteLink.Invite(id, "Asha"), InviteLink.parse("id=${id.uppercase()}&name=Asha"))
    }

    @Test
    fun nameIsOptionalAndTrimmed() {
        assertEquals(InviteLink.Invite(id, ""), InviteLink.parse("https://sri8397.github.io/invite/?id=$id"))
        assertEquals("Asha", InviteLink.parse("https://sri8397.github.io/invite?id=$id&name=%20Asha%20")?.name)
        assertEquals(20, InviteLink.parse("id=$id&name=${"x".repeat(200)}")?.name?.length)
    }

    @Test
    fun rejectsWrongHostSchemePathOrId() {
        assertNull(InviteLink.parse("https://evil.example.com/invite/?id=$id"))
        assertNull(InviteLink.parse("http://sri8397.github.io/invite/?id=$id"))
        assertNull(InviteLink.parse("https://sri8397.github.io/other/?id=$id"))
        assertNull(InviteLink.parse("https://sri8397.github.io.evil.com/invite/?id=$id"))
        assertNull(InviteLink.parse("https://sri8397.github.io/invite/?id=${id.dropLast(1)}"))
        assertNull(InviteLink.parse("https://sri8397.github.io/invite/?id=${"z".repeat(64)}"))
        assertNull(InviteLink.parse("https://sri8397.github.io/invite/"))
        assertNull(InviteLink.parse(""))
        assertNull(InviteLink.parse(null))
    }

    @Test
    fun stripsControlCharactersFromName() {
        assertEquals("AshaX", InviteLink.parse("id=$id&name=Asha%00%0AX")?.name)
    }

    @Test
    fun parsesFullShareTextAndCustomScheme() {
        val shareMessage = "Add me on Suvidha to split expenses: https://sri8397.github.io/invite/?id=$id&name=Asha"
        assertEquals(InviteLink.Invite(id, "Asha"), InviteLink.parse(shareMessage))

        val customScheme = "suvidha://invite?id=$id&name=Asha"
        assertEquals(InviteLink.Invite(id, "Asha"), InviteLink.parse(customScheme))
    }
}
