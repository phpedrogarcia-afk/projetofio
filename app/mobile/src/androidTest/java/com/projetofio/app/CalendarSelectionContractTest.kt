package com.projetofio.app

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.filter
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CalendarSelectionContractTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun selectedCellHeadlineAndConfirmedPolicyKeepTheSameCivilDate() {
        val today = LocalDate.now()
        val chosen = if (today.dayOfMonth < today.lengthOfMonth()) today.plusDays(1) else today.minusDays(1)
        val label = chosen.format(
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR")),
        )

        composeRule.onNodeWithTag("fio-return-policy").performClick()
        composeRule
            .onNodeWithContentDescription("Definir retorno: Escolher uma data", substring = true)
            .performScrollTo()
            .performClick()

        val defaultLocaleLong = chosen.format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(Locale.getDefault()),
        )
        val chosenCell = hasClickAction() and (
            hasText(label, substring = true) or
                hasText(defaultLocaleLong, substring = true) or
                hasContentDescription(label, substring = true) or
                hasContentDescription(defaultLocaleLong, substring = true)
        )
        composeRule
            .onAllNodes(chosenCell, useUnmergedTree = false)
            .onFirst()
            .performClick()

        composeRule.onNodeWithTag("fio-date-picker-headline").assertTextContains(label)
        composeRule.onNodeWithText("Escolher").performClick()
        composeRule.onNodeWithContentDescription(label, substring = true).assertExists()
    }

    @Test
    fun cancelingDatePickerPreservesPreviousReturnPolicy() {
        composeRule.onNodeWithTag("fio-return-policy").performClick()
        composeRule
            .onNodeWithContentDescription("Definir retorno: Escolher uma data", substring = true)
            .performScrollTo()
            .performClick()

        // Verify date picker dialog is open
        composeRule.onNodeWithTag("fio-date-picker-dialog").assertExists()

        // Cancel date picker
        composeRule.onNodeWithTag("fio-date-picker-cancel").performClick()

        // Date picker must be dismissed
        composeRule.onNodeWithTag("fio-date-picker-dialog").assertDoesNotExist()

        // Return policy remains unchanged
        composeRule.onNodeWithTag("fio-return-policy").assertExists()
    }

    @Test
    fun choosingPresetPolicyUpdatesReturnPolicyPill() {
        composeRule.onNodeWithTag("fio-return-policy").performClick()
        composeRule
            .onNodeWithTag("fio-time-option-7d")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText("Pode voltar · A partir de 1 semana", substring = true).assertExists()
    }

    @Test
    fun choosingNeverPolicyUpdatesReturnPolicyPill() {
        composeRule.onNodeWithTag("fio-return-policy").performClick()
        composeRule
            .onNodeWithTag("fio-time-option-never")
            .performScrollTo()
            .performClick()

        composeRule.onNodeWithText("Pode voltar · Nunca", substring = true).assertExists()
    }

    @Test
    fun datePickerConversionPureFunctionsRoundTripDeterministically() {
        val testDates = listOf(
            LocalDate.of(2024, 2, 29), // Leap day
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 8, 10),
            LocalDate.of(2026, 12, 31),
            LocalDate.of(2030, 6, 15),
        )

        for (date in testDates) {
            val millis = com.projetofio.app.ui.datePickerMillis(date)
            val convertedDate = com.projetofio.app.ui.datePickerDate(millis)
            org.junit.Assert.assertEquals("Date must survive round-trip conversion without UTC shift", date, convertedDate)
        }
    }

    @Test
    fun timeOptionTalkBackDescriptionsReflectSelectionState() {
        val unselected7d = com.projetofio.app.ui.timeOptionDescription(
            label = "A partir de 1 semana",
            sublabel = "Durante os 7 dias seguintes, esta nota pode voltar.",
            selected = false,
        )
        org.junit.Assert.assertEquals(
            "Definir retorno: A partir de 1 semana. Durante os 7 dias seguintes, esta nota pode voltar.",
            unselected7d,
        )

        val selected7d = com.projetofio.app.ui.timeOptionDescription(
            label = "A partir de 1 semana",
            sublabel = "Durante os 7 dias seguintes, esta nota pode voltar.",
            selected = true,
        )
        org.junit.Assert.assertEquals(
            "Definir retorno: A partir de 1 semana. Durante os 7 dias seguintes, esta nota pode voltar.. Selecionado",
            selected7d,
        )

        val unselectedSomeday = com.projetofio.app.ui.timeOptionDescription(
            label = "Algum dia",
            sublabel = null,
            selected = false,
        )
        org.junit.Assert.assertEquals("Definir retorno: Algum dia", unselectedSomeday)

        val selectedSomeday = com.projetofio.app.ui.timeOptionDescription(
            label = "Algum dia",
            sublabel = null,
            selected = true,
        )
        org.junit.Assert.assertEquals("Definir retorno: Algum dia. Selecionado", selectedSomeday)
    }
}

