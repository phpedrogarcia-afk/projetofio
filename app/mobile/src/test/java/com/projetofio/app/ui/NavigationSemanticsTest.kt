package com.projetofio.app.ui

import com.projetofio.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationSemanticsTest {

    @Test
    fun bottomNavigationAndItemTestTagsContract() {
        assertEquals("fio-bottom-navigation", bottomNavigationTestTag())
        assertEquals("fio-nav-inicio", navigationItemTestTag(0))
        assertEquals("fio-nav-arquivo", navigationItemTestTag(1))
        assertEquals("fio-nav-voce", navigationItemTestTag(2))
        assertEquals("fio-nav-ajustes", navigationItemTestTag(3))

        // Default fallback for any out-of-range index
        assertEquals("fio-nav-ajustes", navigationItemTestTag(-1))
        assertEquals("fio-nav-ajustes", navigationItemTestTag(4))
        assertEquals("fio-nav-ajustes", navigationItemTestTag(99))
    }

    @Test
    fun destinationsListCanonicalOrderAndLabelsContract() {
        assertEquals(4, destinations.size)
        assertEquals(destinationCount(), destinations.size)

        val expected = listOf(
            Triple(0, "Início", R.drawable.ic_write),
            Triple(1, "Arquivo", R.drawable.ic_archive),
            Triple(2, "Você", R.drawable.ic_user),
            Triple(3, "Ajustes", R.drawable.ic_settings),
        )

        destinations.forEachIndexed { idx, destination ->
            val (expIdx, expLabel, expIcon) = expected[idx]
            assertEquals(expIdx, destination.index)
            assertEquals(expLabel, destination.label)
            assertEquals(expIcon, destination.iconRes)
            assertEquals(destinationLabel(idx), destination.label)
        }
    }

    @Test
    fun navigationAccessibilityDescriptionsAndClickLabelsContract() {
        assertEquals("Abrir Início", navigationItemClickLabel("Início"))
        assertEquals("Abrir Arquivo", navigationItemClickLabel("Arquivo"))
        assertEquals("Abrir Você", navigationItemClickLabel("Você"))
        assertEquals("Abrir Ajustes", navigationItemClickLabel("Ajustes"))

        assertEquals("Abrir Início", navigationItemDescription("Início"))
        assertEquals("Abrir Arquivo", navigationItemDescription("Arquivo"))
        assertEquals("Abrir Você", navigationItemDescription("Você"))
        assertEquals("Abrir Ajustes", navigationItemDescription("Ajustes"))

        // Arbitrary label preserving exact string without manipulation
        assertEquals("Abrir Galáxia", navigationItemClickLabel("Galáxia"))
        assertEquals("Abrir Galáxia", navigationItemDescription("Galáxia"))
    }

    @Test
    fun destinationLabelsExhaustiveMappingContract() {
        assertEquals("Início", destinationLabel(0))
        assertEquals("Arquivo", destinationLabel(1))
        assertEquals("Você", destinationLabel(2))
        assertEquals("Ajustes", destinationLabel(3))

        // Out-of-bounds safety check
        assertEquals("Destino desconhecido", destinationLabel(-1))
        assertEquals("Destino desconhecido", destinationLabel(4))
        assertEquals("Destino desconhecido", destinationLabel(100))
    }

    @Test
    fun destinationModelImmutabilityAndEqualityContract() {
        val dest1 = Destination(0, "Início", R.drawable.ic_write)
        val dest1Copy = dest1.copy()
        val dest2 = Destination(1, "Arquivo", R.drawable.ic_archive)

        assertEquals(dest1, dest1Copy)
        assertEquals(dest1.hashCode(), dest1Copy.hashCode())
        assertNotEquals(dest1, dest2)
        assertNotEquals(dest1.hashCode(), dest2.hashCode())

        // Component accessors
        val (index, label, icon) = dest1
        assertEquals(0, index)
        assertEquals("Início", label)
        assertEquals(R.drawable.ic_write, icon)
    }
}
