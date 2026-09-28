package com.projetofio.app.ui

import com.projetofio.app.domain.ReturnPolicy
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Validates TalkBack semantics, labels, and delivery-window phrasing for Return Policies
 * (Capsule / TimeSheet) in compliance with Invariants I-24, I-27, and I-28.
 */
class ReturnPolicySemanticsTest {

    @Test
    fun returnPolicyLabelFormatsPresetsAndArbitraryDays() {
        assertEquals("A partir de 1 semana", returnPolicyLabel(7))
        assertEquals("A partir de 1 mês", returnPolicyLabel(30))
        assertEquals("A partir de 3 meses", returnPolicyLabel(90))
        assertEquals("A partir de 1 ano", returnPolicyLabel(365))
        assertEquals("A partir de 14 dias", returnPolicyLabel(14))
        assertEquals("A partir de 60 dias", returnPolicyLabel(60))
    }

    @Test
    fun formatReturnPolicyLabelHandlesAllVariants() {
        assertEquals("Algum dia", formatReturnPolicyLabel(ReturnPolicy.Someday))
        assertEquals("A partir de 1 semana", formatReturnPolicyLabel(ReturnPolicy.InPeriod(7)))
        assertEquals("A partir de 1 mês", formatReturnPolicyLabel(ReturnPolicy.InPeriod(30)))
        assertEquals("A partir de 3 meses", formatReturnPolicyLabel(ReturnPolicy.InPeriod(90)))
        assertEquals("A partir de 1 ano", formatReturnPolicyLabel(ReturnPolicy.InPeriod(365)))
        assertEquals("Nunca", formatReturnPolicyLabel(ReturnPolicy.Never))

        val testDate = LocalDate.of(2026, 12, 25)
        val formattedDate = formatReturnPolicyLabel(ReturnPolicy.OnDate(testDate))
        assertTrue(formattedDate.contains("25"))
        assertTrue(formattedDate.contains("2026"))
    }

    @Test
    fun timeOptionDescriptionWithoutSublabel() {
        val unselected = timeOptionDescription("Algum dia", sublabel = null, selected = false)
        val selected = timeOptionDescription("Algum dia", sublabel = null, selected = true)

        assertEquals("Definir retorno: Algum dia", unselected)
        assertEquals("Definir retorno: Algum dia. Selecionado", selected)
    }

    @Test
    fun timeOptionDescriptionWithSublabel() {
        val label = "A partir de 1 semana"
        val sublabel = "Durante os 7 dias seguintes, esta nota pode voltar."

        val unselected = timeOptionDescription(label, sublabel, selected = false)
        val selected = timeOptionDescription(label, sublabel, selected = true)

        assertEquals("Definir retorno: A partir de 1 semana. Durante os 7 dias seguintes, esta nota pode voltar.", unselected)
        assertEquals("Definir retorno: A partir de 1 semana. Durante os 7 dias seguintes, esta nota pode voltar.. Selecionado", selected)
    }

    @Test
    fun neverPolicyExplicitlyPreservesExclusionInvariant() {
        // Invariant I-24 / I-28: Never policy is an unyielding user exclusion
        val label = formatReturnPolicyLabel(ReturnPolicy.Never)
        assertEquals("Nunca", label)

        val description = timeOptionDescription("Nunca", sublabel = null, selected = true)
        assertEquals("Definir retorno: Nunca. Selecionado", description)
    }

    @Test
    fun returnPolicyLabelsUseWindowDeliverySemantics() {
        // ADR-043 / FIO-P19: Opportunity delivery window, not exact second timer
        listOf(7, 30, 90, 365).forEach { days ->
            val label = returnPolicyLabel(days)
            assertTrue("Expected label for $days days to start with 'A partir de '", label.startsWith("A partir de "))
        }
    }
}
