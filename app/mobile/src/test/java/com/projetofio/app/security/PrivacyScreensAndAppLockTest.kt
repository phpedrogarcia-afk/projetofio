package com.projetofio.app.security

import com.projetofio.app.domain.AppLockMode
import com.projetofio.app.ui.appLockChoiceContentDescription
import com.projetofio.app.ui.lockedScreenSubtitle
import com.projetofio.app.ui.privacyCoverContentDescription
import com.projetofio.app.ui.safeOpenFailureMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyScreensAndAppLockTest {
    private val policy = AppLockPolicy()

    @Test
    fun privacyCoverContentDescriptionMatchesExpectedTalkBackAnnouncement() {
        val description = privacyCoverContentDescription()
        assertEquals("Fio. Tela de proteção de privacidade.", description)
    }

    @Test
    fun lockedScreenSubtitleReflectsBiometricAvailability() {
        val availableSubtitle = lockedScreenSubtitle(authenticationAvailable = true)
        val unavailableSubtitle = lockedScreenSubtitle(authenticationAvailable = false)

        assertEquals("Protegido pelo bloqueio do seu aparelho.", availableSubtitle)
        assertEquals("A autenticação do aparelho não está disponível.", unavailableSubtitle)
    }

    @Test
    fun safeOpenFailureMessageReassuresNoDataLoss() {
        val message = safeOpenFailureMessage()
        assertTrue(message.contains("Nada foi apagado"))
        assertTrue(message.contains("segurança"))
    }

    @Test
    fun appLockChoiceContentDescriptionAnnouncesSelectedState() {
        val selectedText = appLockChoiceContentDescription("Pedir sempre que abrir", isSelected = true)
        val unselectedText = appLockChoiceContentDescription("Não pedir desbloqueio", isSelected = false)

        assertEquals("Pedir sempre que abrir. Selecionado atualmente.", selectedText)
        assertEquals("Não pedir desbloqueio. Não selecionado.", unselectedText)
    }

    @Test
    fun appLockPolicyOffNeverLocksEvenAfterExtendedBackground() {
        val oneDayMillis = 86_400_000L
        val startedAt = 10_000L
        val now = startedAt + oneDayMillis

        assertFalse(policy.shouldLock(AppLockMode.OFF, startedAt, now))
        assertFalse(policy.shouldLock(AppLockMode.OFF, null, now))
    }

    @Test
    fun appLockPolicyImmediateLocksImmediatelyOnBackground() {
        assertTrue(policy.shouldLock(AppLockMode.IMMEDIATE, 10_000L, 10_001L))
        assertTrue(policy.shouldLock(AppLockMode.IMMEDIATE, 10_000L, 10_000L))
    }

    @Test
    fun appLockPolicyOneMinuteBoundaryExactness() {
        val startedAt = 1_000L
        assertFalse(policy.shouldLock(AppLockMode.ONE_MINUTE, startedAt, startedAt + 59_999L))
        assertTrue(policy.shouldLock(AppLockMode.ONE_MINUTE, startedAt, startedAt + 60_000L))
        assertTrue(policy.shouldLock(AppLockMode.ONE_MINUTE, startedAt, startedAt + 60_001L))
    }

    @Test
    fun appLockPolicyFiveMinutesBoundaryExactness() {
        val startedAt = 1_000L
        assertFalse(policy.shouldLock(AppLockMode.FIVE_MINUTES, startedAt, startedAt + 299_999L))
        assertTrue(policy.shouldLock(AppLockMode.FIVE_MINUTES, startedAt, startedAt + 300_000L))
        assertTrue(policy.shouldLock(AppLockMode.FIVE_MINUTES, startedAt, startedAt + 300_001L))
    }

    @Test
    fun appLockPolicyNegativeDeltaOrClockSkewFailsClosed() {
        val startedAt = 50_000L
        val skewedNow = 40_000L // System clock skewed backwards
        assertTrue(policy.shouldLock(AppLockMode.ONE_MINUTE, startedAt, skewedNow))
        assertTrue(policy.shouldLock(AppLockMode.FIVE_MINUTES, startedAt, skewedNow))
        assertTrue(policy.shouldLock(AppLockMode.IMMEDIATE, startedAt, skewedNow))
    }

    @Test
    fun appLockPolicyNullBackgroundTimestampFailsClosed() {
        assertTrue(policy.shouldLock(AppLockMode.ONE_MINUTE, null, 10_000L))
        assertTrue(policy.shouldLock(AppLockMode.FIVE_MINUTES, null, 10_000L))
        assertTrue(policy.shouldLock(AppLockMode.IMMEDIATE, null, 10_000L))
    }
}
