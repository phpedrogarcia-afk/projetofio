package com.projetofio.app.ui

import com.projetofio.app.domain.Entry
import com.projetofio.app.ui.profile.ProfileMetrics
import com.projetofio.app.ui.profile.calculateProfileMetrics
import com.projetofio.app.ui.profile.profileAvatarDescription
import com.projetofio.app.ui.profile.profileEditButtonDescription
import com.projetofio.app.ui.profile.profileEphemeralEntriesDescription
import com.projetofio.app.ui.profile.profileFavoriteEntriesDescription
import com.projetofio.app.ui.profile.profileJourneyStartDescription
import com.projetofio.app.ui.profile.profileLockedEntriesDescription
import com.projetofio.app.ui.profile.profilePinnedEntriesDescription
import com.projetofio.app.ui.profile.profileTotalEntriesDescription
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileAndUniverseMetricsTest {

    private val now = Instant.parse("2026-08-20T12:00:00Z")

    private fun sampleEntry(
        id: String,
        content: String = "Conteúdo $id",
        isFavorite: Boolean = false,
        isPinned: Boolean = false,
        lockedUntil: Instant? = null,
        expiresAt: Instant? = null,
    ) = Entry(
        id = id,
        createdAt = now.minusSeconds(3600),
        originalCreatedAt = now.minusSeconds(3600),
        originalTimeZone = "America/Sao_Paulo",
        updatedAt = now.minusSeconds(3600),
        content = content,
        isFavorite = isFavorite,
        isPinned = isPinned,
        lockedUntil = lockedUntil,
        expiresAt = expiresAt,
    )

    @Test
    fun `profile metrics calculate correct totals for pinned, favorite, locked and ephemeral notes`() {
        val entries = listOf(
            sampleEntry("e1", content = "Normal"),
            sampleEntry("e2", content = "Favorita", isFavorite = true),
            sampleEntry("e3", content = "Fixada", isPinned = true),
            sampleEntry("e4", content = "Fixada e Favorita", isFavorite = true, isPinned = true),
            sampleEntry("e5", content = "Lacrada ativa", lockedUntil = now.plusSeconds(86_400)),
            sampleEntry("e6", content = "Lacrada já aberta", lockedUntil = now.minusSeconds(86_400)),
            sampleEntry("e7", content = "Efêmera ativa", expiresAt = now.plusSeconds(86_400)),
            sampleEntry("e8", content = "Efêmera expirada", expiresAt = now.minusSeconds(86_400)),
            sampleEntry("e9", content = "Lacrada futura com expiração posterior", lockedUntil = now.plusSeconds(86_400), expiresAt = now.plusSeconds(86_400 * 7)),
        )

        val totalEntries = entries.size
        val pinnedCount = entries.count { it.isPinned }
        val favoriteCount = entries.count { it.isFavorite }
        val lockedCount = entries.count { it.isLocked(now) }
        val ephemeralCount = entries.count { it.expiresAt != null && !it.isExpired(now) }

        val metrics = calculateProfileMetrics(entries, now)

        assertEquals(9, totalEntries)
        assertEquals(9, metrics.totalEntries)
        assertEquals(2, pinnedCount)
        assertEquals(2, metrics.pinnedCount)
        assertEquals(2, favoriteCount)
        assertEquals(2, metrics.favoriteCount)
        assertEquals(2, lockedCount) // e5 and e9 (e6 is past lock, so it's open)
        assertEquals(2, metrics.lockedCount)
        assertEquals(2, ephemeralCount) // e7 and e9 (e8 is expired)
        assertEquals(2, metrics.ephemeralCount)
    }

    @Test
    fun `universe card descriptors format appropriate semantics for locked, ephemeral and regular notes`() {
        val regular = sampleEntry("e1", content = "Palavras serenas guardadas no Fio")
        val locked = sampleEntry("e2", content = "Segredo selado", lockedUntil = now.plusSeconds(86_400))
        val ephemeral = sampleEntry("e3", content = "Pensamento passageiro do entardecer", expiresAt = now.plusSeconds(86_400))

        // Semantics format validation
        val regularDesc = if (regular.isLocked(now)) "Abrir lembrança lacrada" else "Abrir lembrança: ${regular.content.take(80)}"
        val lockedDesc = if (locked.isLocked(now)) "Abrir lembrança lacrada" else "Abrir lembrança: ${locked.content.take(80)}"
        val ephemeralDesc = when {
            ephemeral.isLocked(now) -> "Abrir lembrança lacrada"
            ephemeral.expiresAt != null && !ephemeral.isExpired(now) -> "Abrir nota efêmera: ${ephemeral.content.take(80)}"
            else -> "Abrir lembrança: ${ephemeral.content.take(80)}"
        }

        assertEquals("Abrir lembrança: Palavras serenas guardadas no Fio", regularDesc)
        assertEquals("Abrir lembrança lacrada", lockedDesc)
        assertEquals("Abrir nota efêmera: Pensamento passageiro do entardecer", ephemeralDesc)

        // Content mask validation for locked notes
        val regularText = if (regular.isLocked(now)) "Memória protegida por lacre temporal" else regular.content.take(80)
        val lockedText = if (locked.isLocked(now)) "Memória protegida por lacre temporal" else locked.content.take(80)

        assertEquals("Palavras serenas guardadas no Fio", regularText)
        assertEquals("Memória protegida por lacre temporal", lockedText)
    }

    @Test
    fun `ephemeral expiration state transitions automatically across time boundary`() {
        val ephemeralEntry = sampleEntry("e1", expiresAt = now.plusSeconds(3600))

        // Before expiry
        assertFalse(ephemeralEntry.isExpired(now))
        assertTrue(ephemeralEntry.expiresAt != null && !ephemeralEntry.isExpired(now))

        // Exactly at expiry
        assertFalse(ephemeralEntry.isExpired(now.plusSeconds(3600))) // now.isAfter(expiresAt) is false at exact instant

        // After expiry
        assertTrue(ephemeralEntry.isExpired(now.plusSeconds(3601)))
        assertFalse(ephemeralEntry.expiresAt != null && !ephemeralEntry.isExpired(now.plusSeconds(3601)))
    }

    @Test
    fun `profile semantic descriptions format clearly for TalkBack`() {
        assertEquals("Selo pessoal de Pedro Garcia", profileAvatarDescription(isConfigured = true, fullName = "Pedro Garcia"))
        assertEquals("Selo pessoal de Você", profileAvatarDescription(isConfigured = false, fullName = null))
        assertEquals("Selo pessoal de Você", profileAvatarDescription(isConfigured = true, fullName = ""))

        assertEquals("Editar perfil do usuário", profileEditButtonDescription(isConfigured = true))
        assertEquals("Completar perfil do usuário", profileEditButtonDescription(isConfigured = false))

        assertEquals("Total de fios guardados: 12", profileTotalEntriesDescription(12))
        assertEquals("Memórias fixadas no topo: 3", profilePinnedEntriesDescription(3))
        assertEquals("Memórias favoritas: 5", profileFavoriteEntriesDescription(5))
        assertEquals("Memórias lacradas no tempo: 2", profileLockedEntriesDescription(2))
        assertEquals("Notas efêmeras ativas: 4", profileEphemeralEntriesDescription(4))
        assertEquals("Início da jornada: 28 de setembro de 2026", profileJourneyStartDescription("28 de setembro de 2026"))
    }

    @Test
    fun `calculateProfileMetrics handles empty list safely without gamification`() {
        val emptyMetrics = calculateProfileMetrics(emptyList(), now)

        assertEquals(0, emptyMetrics.totalEntries)
        assertEquals(0, emptyMetrics.pinnedCount)
        assertEquals(0, emptyMetrics.favoriteCount)
        assertEquals(0, emptyMetrics.lockedCount)
        assertEquals(0, emptyMetrics.ephemeralCount)
    }

    @Test
    fun `onboarding dialog semantic descriptions distinguish new profile from edit`() {
        assertEquals("Entrar no Fio e salvar perfil local", onboardingSubmitButtonDescription(isNewProfile = true))
        assertEquals("Salvar alterações do perfil", onboardingSubmitButtonDescription(isNewProfile = false))

        assertEquals("Dispensar introdução e continuar", onboardingDismissButtonDescription(isNewProfile = true))
        assertEquals("Cancelar alterações", onboardingDismissButtonDescription(isNewProfile = false))
    }

    @Test
    fun `profile metrics data class contract satisfies value equality and copy semantics`() {
        val m1 = ProfileMetrics(totalEntries = 10, pinnedCount = 2, favoriteCount = 3, lockedCount = 1, ephemeralCount = 4)
        val m2 = ProfileMetrics(totalEntries = 10, pinnedCount = 2, favoriteCount = 3, lockedCount = 1, ephemeralCount = 4)
        val m3 = m1.copy(totalEntries = 11)

        assertEquals(m1, m2)
        assertEquals(m1.hashCode(), m2.hashCode())
        assertNotEquals(m1, m3)

        // Destructuring declaration test
        val (total, pinned, favorite, locked, ephemeral) = m1
        assertEquals(10, total)
        assertEquals(2, pinned)
        assertEquals(3, favorite)
        assertEquals(1, locked)
        assertEquals(4, ephemeral)
    }

    @Test
    fun `calculateProfileMetrics handles precise temporal boundary conditions`() {
        // Entry with lock expiring in the future vs now
        val lockedFuture = sampleEntry("l1", lockedUntil = now.plusMillis(1))
        val lockedPast = sampleEntry("l2", lockedUntil = now) // now.isBefore(lockedUntil) is false

        // Entry with ephemeral expiry
        val ephemeralFuture = sampleEntry("e1", expiresAt = now.plusMillis(1))
        val ephemeralPast = sampleEntry("e2", expiresAt = now.minusMillis(1)) // now.isAfter(expiresAt) is true

        // Entry with multiple flags: pinned, favorite and active locked
        val multiFlag = sampleEntry(
            "m1",
            isPinned = true,
            isFavorite = true,
            lockedUntil = now.plusSeconds(3600),
        )

        val metrics = calculateProfileMetrics(listOf(lockedFuture, lockedPast, ephemeralFuture, ephemeralPast, multiFlag), now)

        assertEquals(5, metrics.totalEntries)
        assertEquals(1, metrics.pinnedCount)
        assertEquals(1, metrics.favoriteCount)
        assertEquals(2, metrics.lockedCount) // lockedFuture and multiFlag
        assertEquals(1, metrics.ephemeralCount) // ephemeralFuture only
    }

    @Test
    fun `profile semantic descriptions format zero and large numbers consistently`() {
        assertEquals("Total de fios guardados: 0", profileTotalEntriesDescription(0))
        assertEquals("Memórias fixadas no topo: 0", profilePinnedEntriesDescription(0))
        assertEquals("Memórias favoritas: 0", profileFavoriteEntriesDescription(0))
        assertEquals("Memórias lacradas no tempo: 0", profileLockedEntriesDescription(0))
        assertEquals("Notas efêmeras ativas: 0", profileEphemeralEntriesDescription(0))

        assertEquals("Total de fios guardados: 1000", profileTotalEntriesDescription(1000))
        assertEquals("Memórias fixadas no topo: 50", profilePinnedEntriesDescription(50))
    }

    @Test
    fun `profileAvatarDescription handles whitespace only and null names gracefully`() {
        // Blank names or unconfigured profile fallback to "Você"
        assertEquals("Selo pessoal de Você", profileAvatarDescription(isConfigured = false, fullName = "   "))
        assertEquals("Selo pessoal de Você", profileAvatarDescription(isConfigured = true, fullName = " \t\n "))
        assertEquals("Selo pessoal de Você", profileAvatarDescription(isConfigured = true, fullName = null))

        // Legitimate name formatting
        assertEquals("Selo pessoal de Guimarães Rosa", profileAvatarDescription(isConfigured = true, fullName = "Guimarães Rosa"))
    }

    @Test
    fun `calculateProfileMetrics transitions through time sequence for locked and ephemeral notes`() {
        val entry = sampleEntry(
            id = "time-capsule-1",
            content = "Memória com lacre e expiração",
            lockedUntil = now.plusSeconds(86_400), // 1 day
            expiresAt = now.plusSeconds(86_400 * 7), // 7 days
        )
        val entries = listOf(entry)

        // T0: now (locked and ephemeral active)
        val metricsT0 = calculateProfileMetrics(entries, now)
        assertEquals(1, metricsT0.totalEntries)
        assertEquals(1, metricsT0.lockedCount)
        assertEquals(1, metricsT0.ephemeralCount)

        // T1: 2 days later (lock expired/opened, but ephemeral still active)
        val t1 = now.plusSeconds(86_400 * 2)
        val metricsT1 = calculateProfileMetrics(entries, t1)
        assertEquals(1, metricsT1.totalEntries)
        assertEquals(0, metricsT1.lockedCount)
        assertEquals(1, metricsT1.ephemeralCount)

        // T2: 8 days later (both lock and ephemeral expired)
        val t2 = now.plusSeconds(86_400 * 8)
        val metricsT2 = calculateProfileMetrics(entries, t2)
        assertEquals(1, metricsT2.totalEntries)
        assertEquals(0, metricsT2.lockedCount)
        assertEquals(0, metricsT2.ephemeralCount)
    }

    @Test
    fun `profileAvatarDescription strictly requires isConfigured true to use full name`() {
        // Even with non-blank name, if isConfigured is false, it MUST return "Selo pessoal de Você"
        assertEquals("Selo pessoal de Você", profileAvatarDescription(isConfigured = false, fullName = "Clarice Lispector"))
        assertEquals("Selo pessoal de Você", profileAvatarDescription(isConfigured = false, fullName = "Carlos Drummond"))
        assertEquals("Selo pessoal de Você", profileAvatarDescription(isConfigured = false, fullName = "Fio"))

        // Only when isConfigured is true AND fullName is non-blank does it use the full name
        assertEquals("Selo pessoal de Clarice Lispector", profileAvatarDescription(isConfigured = true, fullName = "Clarice Lispector"))
        assertEquals("Selo pessoal de Carlos Drummond", profileAvatarDescription(isConfigured = true, fullName = "Carlos Drummond"))
    }

    @Test
    fun `universe card descriptors format content truncation and expired ephemeral fallback correctly`() {
        // Content exactly 80 chars
        val exact80 = "A".repeat(80)
        val entry80 = sampleEntry("e80", content = exact80)
        val desc80 = if (entry80.isLocked(now)) "Abrir lembrança lacrada" else "Abrir lembrança: ${entry80.content.take(80)}"
        assertEquals("Abrir lembrança: $exact80", desc80)

        // Content > 80 chars (truncated)
        val longContent = "Palavras que continuam além dos limites visíveis do card e se estendem pelo horizonte da memória pessoal..."
        val entryLong = sampleEntry("elong", content = longContent)
        val descLong = if (entryLong.isLocked(now)) "Abrir lembrança lacrada" else "Abrir lembrança: ${entryLong.content.take(80)}"
        assertEquals("Abrir lembrança: ${longContent.take(80)}", descLong)
        assertEquals(80, longContent.take(80).length)

        // Ephemeral note that is already expired
        val expiredEphemeral = sampleEntry("exp", content = "Nota expirada", expiresAt = now.minusSeconds(10))
        val expiredDesc = when {
            expiredEphemeral.isLocked(now) -> "Abrir lembrança lacrada"
            expiredEphemeral.expiresAt != null && !expiredEphemeral.isExpired(now) -> "Abrir nota efêmera: ${expiredEphemeral.content.take(80)}"
            else -> "Abrir lembrança: ${expiredEphemeral.content.take(80)}"
        }
        assertEquals("Abrir lembrança: Nota expirada", expiredDesc)
    }

    @Test
    fun `profileJourneyStartDescription formats correctly across distinct date milestones`() {
        assertEquals(
            "Início da jornada: 29 de fevereiro de 2024",
            profileJourneyStartDescription("29 de fevereiro de 2024"),
        )
        assertEquals(
            "Início da jornada: 1 de janeiro de 2000",
            profileJourneyStartDescription("1 de janeiro de 2000"),
        )
        assertEquals(
            "Início da jornada: 31 de dezembro de 2099",
            profileJourneyStartDescription("31 de dezembro de 2099"),
        )
    }

    @Test
    fun `profileEditButtonDescription distinguishes configured from unconfigured state`() {
        assertEquals("Editar perfil do usuário", profileEditButtonDescription(isConfigured = true))
        assertEquals("Completar perfil do usuário", profileEditButtonDescription(isConfigured = false))
    }
}

