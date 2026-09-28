package com.projetofio.app.ui

import com.projetofio.app.domain.ReturnConsentState
import org.junit.Assert.assertEquals
import org.junit.Test

class FirstCapsuleOnboardingTest {

    @Test
    fun firstSaveWhenConsentNotConfiguredShowsExtendedConfirmation() {
        // ADR-044: The very first save of the installation's life confirms with
        // "Guardado. O tempo cuida do resto."
        // Works whether Room has 0 entries (pre-emission) or 1 entry (post-insert emission)
        val copyPreInsert = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.NOT_CONFIGURED,
            entryCount = 0,
            savedNotice = true,
        )
        assertEquals("Guardado. O tempo cuida do resto.", copyPreInsert)

        val copyPostInsert = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.NOT_CONFIGURED,
            entryCount = 1,
            savedNotice = true,
        )
        assertEquals("Guardado. O tempo cuida do resto.", copyPostInsert)
    }

    @Test
    fun secondOrSubsequentSaveShowsRestrainedConfirmation() {
        // ADR-044 / ADR-014: Subsequent saves confirm only with "Guardado."
        val copySecond = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.NOT_CONFIGURED,
            entryCount = 2,
            savedNotice = true,
        )
        assertEquals("Guardado.", copySecond)

        val copySubsequent = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.NOT_CONFIGURED,
            entryCount = 15,
            savedNotice = true,
        )
        assertEquals("Guardado.", copySubsequent)
    }

    @Test
    fun savingWithReturnsEnabledShowsRestrainedConfirmation() {
        // Once Returns are configured / enabled or paused, saves always show restrained "Guardado."
        val copyEnabled = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.ENABLED,
            entryCount = 1,
            savedNotice = true,
        )
        assertEquals("Guardado.", copyEnabled)

        val copyPaused = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.PAUSED,
            entryCount = 1,
            savedNotice = true,
        )
        assertEquals("Guardado.", copyPaused)
    }

    @Test
    fun whenSavedNoticeIsFalseDefaultsToRestrainedConfirmation() {
        val copyNoNotice = resolveSaveConfirmationCopy(
            returnConsentState = ReturnConsentState.NOT_CONFIGURED,
            entryCount = 0,
            savedNotice = false,
        )
        assertEquals("Guardado.", copyNoNotice)
    }
}
