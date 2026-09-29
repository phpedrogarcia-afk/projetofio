package com.projetofio.app

import com.projetofio.app.ui.profile.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class UserProfileTest {

    @Test
    fun userProfile_initialsCalculation() {
        val p1 = UserProfile("Pedro", "Souza", "p@f.com")
        assertEquals("PS", p1.initials)
        assertEquals("Pedro Souza", p1.fullName)

        val p2 = UserProfile("Maria", "", "")
        assertEquals("M", p2.initials)
        assertEquals("Maria", p2.fullName)

        val p3 = UserProfile("", "", "")
        assertEquals("F", p3.initials)
        assertEquals("", p3.fullName)
    }

    @Test
    fun userProfile_preservesCreatedAt() {
        val now = Instant.now()
        val p = UserProfile("Ana", "Clara", "ana@fio.app", now)
        assertEquals(now, p.createdAt)
        assertEquals("Ana Clara", p.fullName)
        assertEquals("AC", p.initials)
    }

    @Test
    fun userProfile_trimming() {
        val p = UserProfile("  Carlos ", "  Lima ", " carlos@fio.app ")
        assertEquals("CL", p.initials)
    }

    @Test
    fun userProfile_whitespaceLastNameTreatedAsBlank() {
        // lastName of only spaces is blank — fullName should be only firstName
        val p = UserProfile("Sofia", "   ", "sofia@fio.app")
        assertEquals("Sofia", p.fullName)
        // initials: lastName.trim().take(1) == "" so only first initial
        assertEquals("S", p.initials)
    }

    @Test
    fun userProfile_lowercaseInputProducesUppercaseInitials() {
        val p = UserProfile("alice", "batista", "ab@fio.app")
        assertEquals("AB", p.initials)
        assertEquals("alice batista", p.fullName)
    }

    @Test
    fun userProfile_bothNamesBlankProducesFallbackInitialAndEmptyFullName() {
        val p = UserProfile("", "", "only@email.com")
        assertEquals("F", p.initials)
        assertEquals("", p.fullName)
    }

    @Test
    fun userProfile_multiCharNamesTakeOnlyFirstChar() {
        val p = UserProfile("Roberto", "Drummond", "rd@fio.app")
        assertEquals("RD", p.initials)
        assertEquals("Roberto Drummond", p.fullName)
    }
}