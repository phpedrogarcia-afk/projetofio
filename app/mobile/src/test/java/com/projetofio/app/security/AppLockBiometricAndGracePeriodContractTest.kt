package com.projetofio.app.security

import com.projetofio.app.domain.AppLockMode
import com.projetofio.app.ui.appLockChoiceContentDescription
import com.projetofio.app.ui.disableLockConfirmDescription
import com.projetofio.app.ui.disableLockDismissDescription
import com.projetofio.app.ui.lockedDisableConfirmTestTag
import com.projetofio.app.ui.lockedDisableConfirmText
import com.projetofio.app.ui.lockedDisableDialogMessage
import com.projetofio.app.ui.lockedDisableDialogTestTag
import com.projetofio.app.ui.lockedDisableDialogTitle
import com.projetofio.app.ui.lockedDisableDismissTestTag
import com.projetofio.app.ui.lockedDisableDismissText
import com.projetofio.app.ui.lockedReviewButtonDescription
import com.projetofio.app.ui.lockedReviewButtonTestTag
import com.projetofio.app.ui.lockedReviewButtonText
import com.projetofio.app.ui.lockedScreenSubtitle
import com.projetofio.app.ui.lockedScreenTestTag
import com.projetofio.app.ui.lockedUnlockButtonDescription
import com.projetofio.app.ui.lockedUnlockButtonTestTag
import com.projetofio.app.ui.lockedUnlockButtonText
import com.projetofio.app.ui.privacyCoverContentDescription
import com.projetofio.app.ui.privacyCoverTestTag
import com.projetofio.app.ui.safeOpenFailureMessage
import com.projetofio.app.ui.safeOpenFailureTestTag
import com.projetofio.app.ui.appLockChoiceLabel
import com.projetofio.app.ui.appLockSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Invariants I-14, I-17, I-18 & ADR-038 / ADR-040:
 * App Lock, Biometric Prompt, and Grace Period Contract.
 *
 * Verifies biometric prompt titles and subtitles, AppLockMode choice labels and summaries,
 * fail-closed grace period calculations under clock skew/null timestamps, PrivacyCover
 * TalkBack announcements, and locked screen fallback dialog semantics.
 */
class AppLockBiometricAndGracePeriodContractTest {

    private val policy = AppLockPolicy()

    @Test
    fun appLockModeChoicesLabelsAndSummariesContract() {
        val modes = AppLockMode.values()
        assertEquals("AppLockMode must have exactly 4 modes", 4, modes.size)

        // Labels
        assertEquals("Não pedir desbloqueio", appLockChoiceLabel(AppLockMode.OFF))
        assertEquals("Pedir sempre que abrir", appLockChoiceLabel(AppLockMode.IMMEDIATE))
        assertEquals("Pedir após 1 minuto fora", appLockChoiceLabel(AppLockMode.ONE_MINUTE))
        assertEquals("Pedir após 5 minutos fora", appLockChoiceLabel(AppLockMode.FIVE_MINUTES))

        // Summaries
        assertEquals("O Fio não pede desbloqueio ao abrir.", appLockSummary(AppLockMode.OFF))
        assertEquals("O Fio pede desbloqueio sempre que é aberto.", appLockSummary(AppLockMode.IMMEDIATE))
        assertEquals("O Fio pede após 1 minuto fora do app.", appLockSummary(AppLockMode.ONE_MINUTE))
        assertEquals("O Fio pede após 5 minutos fora do app.", appLockSummary(AppLockMode.FIVE_MINUTES))

        // Choice TalkBack accessibility descriptions
        assertEquals(
            "Pedir sempre que abrir. Selecionado atualmente.",
            appLockChoiceContentDescription("Pedir sempre que abrir", isSelected = true),
        )
        assertEquals(
            "Pedir após 1 minuto fora. Não selecionado.",
            appLockChoiceContentDescription("Pedir após 1 minuto fora", isSelected = false),
        )
    }

    @Test
    fun deviceAuthenticatorPromptTitlesAndSubtitlesContract() {
        assertEquals(
            "Use a proteção configurada no seu dispositivo",
            deviceAuthPromptSubtitle(),
        )
        assertEquals("Abrir o Fio", deviceAuthOpenFioTitle())
        assertEquals("Confirmar identidade", deviceAuthConfirmIdentityTitle())
        assertEquals("Confirmar ação protegida", deviceAuthConfirmActionTitle())
    }

    @Test
    fun privacyCoverAndLockedScreenSemanticsAndTestTagsContract() {
        // PrivacyCover
        assertEquals("fio-privacy-cover", privacyCoverTestTag())
        assertEquals("Fio. Tela de proteção de privacidade.", privacyCoverContentDescription())

        // LockedScreen
        assertEquals("fio-locked-screen", lockedScreenTestTag())
        assertEquals("fio-locked-unlock-button", lockedUnlockButtonTestTag())
        assertEquals("fio-locked-review-button", lockedReviewButtonTestTag())
        assertEquals("fio-locked-disable-dialog", lockedDisableDialogTestTag())
        assertEquals("fio-locked-disable-confirm", lockedDisableConfirmTestTag())
        assertEquals("fio-locked-disable-dismiss", lockedDisableDismissTestTag())
        assertEquals("fio-safe-open-failure", safeOpenFailureTestTag())

        // Action button text and accessibility descriptions
        assertEquals("Abrir", lockedUnlockButtonText())
        assertEquals("Desbloquear o Fio com a autenticação do aparelho", lockedUnlockButtonDescription())
        assertEquals("Rever bloqueio", lockedReviewButtonText())
        assertEquals("Rever bloqueio do Fio", lockedReviewButtonDescription())

        // Dialog buttons
        assertEquals("Desativar e continuar", lockedDisableConfirmText())
        assertEquals("Manter bloqueado", lockedDisableDismissText())
        assertEquals("Desativar bloqueio adicional e continuar", disableLockConfirmDescription())
        assertEquals("Manter o Fio bloqueado", disableLockDismissDescription())
    }

    @Test
    fun appLockGracePeriodFailClosedAndClockSkewContract() {
        val t0 = 100_000L

        // 1. Clock skew backward (nowMillis < backgroundStartedAtMillis) must fail closed (lock immediately)
        assertTrue(policy.shouldLock(AppLockMode.ONE_MINUTE, backgroundStartedAtMillis = t0, nowMillis = t0 - 1000L))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.ONE_MINUTE, t0, t0 - 1000L))

        assertTrue(policy.shouldLock(AppLockMode.FIVE_MINUTES, backgroundStartedAtMillis = t0, nowMillis = t0 - 1000L))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.FIVE_MINUTES, t0, t0 - 1000L))

        // 2. Null backgroundStartedAtMillis must fail closed for active modes
        assertTrue(policy.shouldLock(AppLockMode.IMMEDIATE, null, t0))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.IMMEDIATE, null, t0))

        assertTrue(policy.shouldLock(AppLockMode.ONE_MINUTE, null, t0))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.ONE_MINUTE, null, t0))

        assertTrue(policy.shouldLock(AppLockMode.FIVE_MINUTES, null, t0))
        assertEquals(0L, policy.remainingGracePeriodMillis(AppLockMode.FIVE_MINUTES, null, t0))

        // But OFF mode never locks even with null timestamp
        assertFalse(policy.shouldLock(AppLockMode.OFF, null, t0))
        assertEquals(Long.MAX_VALUE, policy.remainingGracePeriodMillis(AppLockMode.OFF, null, t0))
    }

    @Test
    fun lockedSubtitleAndSafeOpenFailureIntegrityContract() {
        // Subtitles based on hardware biometric availability
        val availableSubtitle = lockedScreenSubtitle(authenticationAvailable = true)
        val unavailableSubtitle = lockedScreenSubtitle(authenticationAvailable = false)

        assertEquals("Protegido pelo bloqueio do seu aparelho.", availableSubtitle)
        assertEquals("A autenticação do aparelho não está disponível.", unavailableSubtitle)

        // Dialog copy ensures user understands content remains encrypted (ADR-040)
        val dialogTitle = lockedDisableDialogTitle()
        val dialogMsg = lockedDisableDialogMessage()

        assertEquals("Desativar o bloqueio do Fio?", dialogTitle)
        assertTrue("Dialog must state Android authentication is unavailable", dialogMsg.contains("A autenticação do Android não está disponível."))
        assertTrue("Dialog must reassure content remains encrypted in storage", dialogMsg.contains("O conteúdo continuará cifrado no armazenamento"))

        // Safe open failure message reassures no data was deleted (Invariants I-01, I-08)
        val safeOpenMsg = safeOpenFailureMessage()
        assertTrue("Safe open failure must explicitly state nothing was deleted", safeOpenMsg.contains("Nada foi apagado."))
        assertTrue("Safe open failure must state local data could not be safely opened", safeOpenMsg.contains("Os dados locais não puderam ser abertos com segurança."))
    }
}
