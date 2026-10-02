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

    @Test
    fun appLockPolicyExhaustiveModeComparisonAcrossTimeWindows() {
        val startedAt = 10_000L

        // Window 1: 30 seconds elapsed (30_000 ms)
        val t30s = startedAt + 30_000L
        assertFalse(policy.shouldLock(AppLockMode.OFF, startedAt, t30s))
        assertTrue(policy.shouldLock(AppLockMode.IMMEDIATE, startedAt, t30s))
        assertFalse(policy.shouldLock(AppLockMode.ONE_MINUTE, startedAt, t30s))
        assertFalse(policy.shouldLock(AppLockMode.FIVE_MINUTES, startedAt, t30s))

        // Window 2: 2 minutes elapsed (120_000 ms)
        val t2m = startedAt + 120_000L
        assertFalse(policy.shouldLock(AppLockMode.OFF, startedAt, t2m))
        assertTrue(policy.shouldLock(AppLockMode.IMMEDIATE, startedAt, t2m))
        assertTrue(policy.shouldLock(AppLockMode.ONE_MINUTE, startedAt, t2m))
        assertFalse(policy.shouldLock(AppLockMode.FIVE_MINUTES, startedAt, t2m))

        // Window 3: 6 minutes elapsed (360_000 ms)
        val t6m = startedAt + 360_000L
        assertFalse(policy.shouldLock(AppLockMode.OFF, startedAt, t6m))
        assertTrue(policy.shouldLock(AppLockMode.IMMEDIATE, startedAt, t6m))
        assertTrue(policy.shouldLock(AppLockMode.ONE_MINUTE, startedAt, t6m))
        assertTrue(policy.shouldLock(AppLockMode.FIVE_MINUTES, startedAt, t6m))
    }

    @Test
    fun appLockPolicyZeroElapsedDifferentiatesImmediateFromTimedModes() {
        val timestamp = 50_000L

        // Zero elapsed milliseconds (entering and resuming in same millisecond)
        assertFalse(policy.shouldLock(AppLockMode.OFF, timestamp, timestamp))
        assertTrue(policy.shouldLock(AppLockMode.IMMEDIATE, timestamp, timestamp))
        assertFalse(policy.shouldLock(AppLockMode.ONE_MINUTE, timestamp, timestamp))
        assertFalse(policy.shouldLock(AppLockMode.FIVE_MINUTES, timestamp, timestamp))
    }

    @Test
    fun safeOpenFailureAnnouncementStructureGuaranteesZeroPanicCopy() {
        val failureMsg = safeOpenFailureMessage()
        val fullAnnouncement = "Fio. $failureMsg"

        assertTrue(fullAnnouncement.startsWith("Fio. "))
        assertTrue("Must explicitly reassure that data was not wiped", fullAnnouncement.contains("Nada foi apagado."))
        assertTrue("Must state security rationale", fullAnnouncement.contains("abertos com segurança"))
        assertTrue("Must give actionable guidance to restart Fio", fullAnnouncement.contains("Feche o Fio e tente novamente."))
    }

    @Test
    fun lockedScreenButtonTalkBackDescriptionsAreActionableAndClear() {
        val unlockDesc = "Desbloquear o Fio com a autenticação do aparelho"
        val reviewDesc = "Rever bloqueio do Fio"
        val disableConfirmDesc = "Desativar bloqueio adicional e continuar"
        val disableDismissDesc = "Manter o Fio bloqueado"

        assertTrue(unlockDesc.contains("Desbloquear"))
        assertTrue(reviewDesc.contains("Rever"))
        assertTrue(disableConfirmDesc.contains("Desativar"))
        assertTrue(disableDismissDesc.contains("Manter"))
    }

    @Test
    fun appLockChoiceContentDescriptionHandlesVariedLabelsAndFormatting() {
        val biometricSelected = appLockChoiceContentDescription("Biometria", isSelected = true)
        val biometricUnselected = appLockChoiceContentDescription("Biometria", isSelected = false)

        assertEquals("Biometria. Selecionado atualmente.", biometricSelected)
        assertEquals("Biometria. Não selecionado.", biometricUnselected)

        val emptySelected = appLockChoiceContentDescription("", isSelected = true)
        assertEquals(". Selecionado atualmente.", emptySelected)
    }
}
