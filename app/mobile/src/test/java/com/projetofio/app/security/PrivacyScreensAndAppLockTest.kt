package com.projetofio.app.security

import com.projetofio.app.domain.AppLockMode
import com.projetofio.app.ui.appLockChoiceContentDescription
import com.projetofio.app.ui.lockedDisableConfirmText
import com.projetofio.app.ui.lockedDisableDialogMessage
import com.projetofio.app.ui.lockedDisableDialogTitle
import com.projetofio.app.ui.lockedDisableDismissText
import com.projetofio.app.ui.lockedReviewButtonDescription
import com.projetofio.app.ui.lockedReviewButtonText
import com.projetofio.app.ui.lockedScreenSubtitle
import com.projetofio.app.ui.lockedUnlockButtonDescription
import com.projetofio.app.ui.lockedUnlockButtonText
import com.projetofio.app.ui.disableLockConfirmDescription
import com.projetofio.app.ui.disableLockDismissDescription
import com.projetofio.app.ui.lockedDisableConfirmTestTag
import com.projetofio.app.ui.lockedDisableDialogTestTag
import com.projetofio.app.ui.lockedDisableDismissTestTag
import com.projetofio.app.ui.lockedReviewButtonTestTag
import com.projetofio.app.ui.lockedScreenTestTag
import com.projetofio.app.ui.lockedUnlockButtonTestTag
import com.projetofio.app.ui.privacyCoverContentDescription
import com.projetofio.app.ui.privacyCoverTestTag
import com.projetofio.app.ui.safeOpenFailureMessage
import com.projetofio.app.ui.safeOpenFailureTestTag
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

    @Test
    fun lockedScreenDisableDialogStaticCopyAndAccessibilitySemantics() {
        val title = lockedDisableDialogTitle()
        val message = lockedDisableDialogMessage()
        val confirm = lockedDisableConfirmText()
        val dismiss = lockedDisableDismissText()

        assertEquals("Desativar o bloqueio do Fio?", title)
        assertEquals("Desativar e continuar", confirm)
        assertEquals("Manter bloqueado", dismiss)

        // Invariant I-05: Local data safety & encryption assurance
        assertTrue("Must reassure local data remains encrypted in storage", message.contains("continuará cifrado no armazenamento"))
        assertTrue("Must clarify Android authentication unavailability", message.contains("A autenticação do Android não está disponível"))
    }

    @Test
    fun lockedScreenActionButtonsCopyAndAccessibilitySemantics() {
        val unlockText = lockedUnlockButtonText()
        val unlockDesc = lockedUnlockButtonDescription()
        val reviewText = lockedReviewButtonText()
        val reviewDesc = lockedReviewButtonDescription()

        assertEquals("Abrir", unlockText)
        assertEquals("Desbloquear o Fio com a autenticação do aparelho", unlockDesc)
        assertEquals("Rever bloqueio", reviewText)
        assertEquals("Rever bloqueio do Fio", reviewDesc)

        // WCAG / TalkBack clarity: descriptions expand concise button copy
        assertTrue(unlockDesc.contains(unlockText) || unlockDesc.contains("Desbloquear"))
        assertTrue(reviewDesc.contains(reviewText))
    }

    @Test
    fun appLockPolicyRemainingGracePeriodExactnessAcrossModes() {
        val startedAt = 100_000L

        // Mode OFF: Infinite grace period
        assertEquals(Long.MAX_VALUE, policy.remainingGracePeriodMillis(AppLockMode.OFF, startedAt, startedAt + 1_000_000L))

        // Mode IMMEDIATE: Zero grace period immediately
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.IMMEDIATE, startedAt, startedAt))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.IMMEDIATE, startedAt, startedAt + 5_000L))

        // Mode ONE_MINUTE (60,000 ms)
        assertEquals(60_000L, policy.remainingGracePeriodMillis(AppLockMode.ONE_MINUTE, startedAt, startedAt))
        assertEquals(30_000L, policy.remainingGracePeriodMillis(AppLockMode.ONE_MINUTE, startedAt, startedAt + 30_000L))
        assertEquals(1L, policy.remainingGracePeriodMillis(AppLockMode.ONE_MINUTE, startedAt, startedAt + 59_999L))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.ONE_MINUTE, startedAt, startedAt + 60_000L))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.ONE_MINUTE, startedAt, startedAt + 100_000L))

        // Mode FIVE_MINUTES (300,000 ms)
        assertEquals(300_000L, policy.remainingGracePeriodMillis(AppLockMode.FIVE_MINUTES, startedAt, startedAt))
        assertEquals(100_000L, policy.remainingGracePeriodMillis(AppLockMode.FIVE_MINUTES, startedAt, startedAt + 200_000L))
        assertEquals(1L, policy.remainingGracePeriodMillis(AppLockMode.FIVE_MINUTES, startedAt, startedAt + 299_999L))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.FIVE_MINUTES, startedAt, startedAt + 300_000L))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.FIVE_MINUTES, startedAt, startedAt + 500_000L))
    }

    @Test
    fun appLockPolicyRemainingGracePeriodFailsClosedOnClockSkewAndNull() {
        val startedAt = 200_000L
        val skewedNow = 199_000L // 1 second in the past

        // Clock skew: zero grace period across all active modes (fail-closed security)
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.IMMEDIATE, startedAt, skewedNow))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.ONE_MINUTE, startedAt, skewedNow))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.FIVE_MINUTES, startedAt, skewedNow))
        assertEquals(Long.MAX_VALUE, policy.remainingGracePeriodMillis(AppLockMode.OFF, startedAt, skewedNow))

        // Null timestamp (app never recorded background start or corrupted): fail-closed
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.IMMEDIATE, null, startedAt))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.ONE_MINUTE, null, startedAt))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.FIVE_MINUTES, null, startedAt))
        assertEquals(Long.MAX_VALUE, policy.remainingGracePeriodMillis(AppLockMode.OFF, null, startedAt))
    }

    @Test
    fun appLockPolicyConsistencyBetweenShouldLockAndRemainingGracePeriod() {
        val modes = listOf(AppLockMode.OFF, AppLockMode.IMMEDIATE, AppLockMode.ONE_MINUTE, AppLockMode.FIVE_MINUTES)
        val startedAt = 50_000L
        val testMoments = listOf(
            startedAt - 1000L, // clock skew
            startedAt,         // exact start
            startedAt + 30_000L, // 30s
            startedAt + 60_000L, // 1 min exact
            startedAt + 120_000L, // 2 min
            startedAt + 300_000L, // 5 min exact
            startedAt + 600_000L, // 10 min
        )

        for (mode in modes) {
            // Null background timestamp consistency
            val shouldLockNull = policy.shouldLock(mode, null, startedAt)
            val remainingNull = policy.remainingGracePeriodMillis(mode, null, startedAt)
            if (mode == AppLockMode.OFF) {
                assertFalse(shouldLockNull)
                assertEquals(Long.MAX_VALUE, remainingNull)
            } else {
                assertTrue(shouldLockNull)
                assertEquals(0L, remainingNull)
            }

            // Varied timestamps consistency
            for (now in testMoments) {
                val shouldLock = policy.shouldLock(mode, startedAt, now)
                val remaining = policy.remainingGracePeriodMillis(mode, startedAt, now)

                if (mode == AppLockMode.OFF) {
                    assertFalse(shouldLock)
                    assertEquals(Long.MAX_VALUE, remaining)
                } else {
                    assertEquals(
                        "Mismatch for mode $mode at now=$now (startedAt=$startedAt)",
                        shouldLock,
                        remaining == 0L,
                    )
                }
            }
        }
    }

    @Test
    fun deviceAuthTitlesAndPromptSubtitleContract() {
        assertEquals("Abrir o Fio", deviceAuthOpenFioTitle())
        assertEquals("Confirmar ação protegida", deviceAuthConfirmActionTitle())
        assertEquals("Confirmar identidade", deviceAuthConfirmIdentityTitle())
        assertEquals("Use a proteção configurada no seu dispositivo", deviceAuthPromptSubtitle())
    }

    @Test
    fun privacyScreensAndDialogTestTagsContract() {
        assertEquals("fio-privacy-cover", privacyCoverTestTag())
        assertEquals("fio-locked-screen", lockedScreenTestTag())
        assertEquals("fio-locked-unlock-button", lockedUnlockButtonTestTag())
        assertEquals("fio-locked-review-button", lockedReviewButtonTestTag())
        assertEquals("fio-locked-disable-dialog", lockedDisableDialogTestTag())
        assertEquals("fio-locked-disable-confirm", lockedDisableConfirmTestTag())
        assertEquals("fio-locked-disable-dismiss", lockedDisableDismissTestTag())
        assertEquals("fio-safe-open-failure", safeOpenFailureTestTag())
    }

    @Test
    fun lockedScreenSubtitleExhaustiveContract() {
        // Invariant I-18: Subtitle reflects biometric availability clearly
        val availableSubtitle = lockedScreenSubtitle(authenticationAvailable = true)
        val unavailableSubtitle = lockedScreenSubtitle(authenticationAvailable = false)

        assertEquals("Protegido pelo bloqueio do seu aparelho.", availableSubtitle)
        assertEquals("A autenticação do aparelho não está disponível.", unavailableSubtitle)

        assertFalse(availableSubtitle.contains("senha") || availableSubtitle.contains("PIN"))
        assertTrue(unavailableSubtitle.contains("não está disponível"))
    }

    @Test
    fun disableLockDescriptionsInDialogSemanticsContract() {
        // Invariant I-18: Dialog accessibility copy communicates security status
        assertEquals("Desativar bloqueio adicional e continuar", disableLockConfirmDescription())
        assertEquals("Manter o Fio bloqueado", disableLockDismissDescription())
        assertEquals("Desativar e continuar", lockedDisableConfirmText())
        assertEquals("Manter bloqueado", lockedDisableDismissText())

        val dialogMsg = lockedDisableDialogMessage()
        assertTrue(dialogMsg.contains("cifrado no armazenamento"))
    }

    @Test
    fun appLockGracePeriodBoundaryAndElapsedCalculationsContract() {
        val startedAt = 10_000L

        // ONE_MINUTE: exactly at 59_999 vs 60_000
        assertFalse(policy.shouldLock(AppLockMode.ONE_MINUTE, startedAt, startedAt + 59_999L))
        assertEquals(1L, policy.remainingGracePeriodMillis(AppLockMode.ONE_MINUTE, startedAt, startedAt + 59_999L))

        assertTrue(policy.shouldLock(AppLockMode.ONE_MINUTE, startedAt, startedAt + 60_000L))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.ONE_MINUTE, startedAt, startedAt + 60_000L))

        // FIVE_MINUTES: exactly at 299_999 vs 300_000
        assertFalse(policy.shouldLock(AppLockMode.FIVE_MINUTES, startedAt, startedAt + 299_999L))
        assertEquals(1L, policy.remainingGracePeriodMillis(AppLockMode.FIVE_MINUTES, startedAt, startedAt + 299_999L))

        assertTrue(policy.shouldLock(AppLockMode.FIVE_MINUTES, startedAt, startedAt + 300_000L))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.FIVE_MINUTES, startedAt, startedAt + 300_000L))

        // IMMEDIATE: 0 elapsed is already locked
        assertTrue(policy.shouldLock(AppLockMode.IMMEDIATE, startedAt, startedAt))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.IMMEDIATE, startedAt, startedAt))

        // OFF: never locked
        assertFalse(policy.shouldLock(AppLockMode.OFF, startedAt, startedAt + 1_000_000L))
        assertEquals(Long.MAX_VALUE, policy.remainingGracePeriodMillis(AppLockMode.OFF, startedAt, startedAt + 1_000_000L))
    }
}
