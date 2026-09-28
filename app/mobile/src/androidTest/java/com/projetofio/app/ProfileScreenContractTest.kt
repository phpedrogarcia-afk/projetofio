package com.projetofio.app

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.domain.Entry
import com.projetofio.app.ui.FioUiState
import com.projetofio.app.ui.profile.ProfileScreen
import com.projetofio.app.ui.profile.UserProfile
import com.projetofio.app.ui.profile.profileAvatarDescription
import com.projetofio.app.ui.profile.profileEditButtonDescription
import com.projetofio.app.ui.profile.profileEphemeralEntriesDescription
import com.projetofio.app.ui.profile.profileFavoriteEntriesDescription
import com.projetofio.app.ui.profile.profileJourneyStartDescription
import com.projetofio.app.ui.profile.profileLockedEntriesDescription
import com.projetofio.app.ui.profile.profilePinnedEntriesDescription
import com.projetofio.app.ui.profile.profileTotalEntriesDescription
import com.projetofio.app.ui.theme.FioTheme
import com.projetofio.app.ui.theme.FioVisualTheme
import java.time.Instant
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileScreenContractTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val baseInstant = Instant.parse("2026-06-01T12:00:00Z")

    private val sampleProfile = UserProfile(
        firstName = "Helena",
        lastName = "Silva",
        email = "helena@exemplo.com",
        createdAt = Instant.parse("2026-01-10T12:00:00Z"),
    )

    private fun createEntry(
        id: String,
        content: String = "Conteúdo de teste",
        isPinned: Boolean = false,
        isFavorite: Boolean = false,
        lockedUntil: Instant? = null,
        expiresAt: Instant? = null,
    ) = Entry(
        id = id,
        createdAt = baseInstant,
        originalCreatedAt = baseInstant,
        originalTimeZone = "UTC",
        updatedAt = baseInstant,
        content = content,
        isPinned = isPinned,
        isFavorite = isFavorite,
        lockedUntil = lockedUntil,
        expiresAt = expiresAt,
    )

    @Test
    fun profileScreenUnconfiguredShowsPromptAndCompleteButton() {
        var editClicked = false

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ProfileScreen(
                    state = FioUiState(entries = emptyList()),
                    profile = null,
                    padding = PaddingValues(0.dp),
                    onEditProfile = { editClicked = true },
                )
            }
        }

        // Title with heading semantics
        composeRule.onNodeWithTag("fio-profile-title").assertIsDisplayed()
        composeRule.onNodeWithText("Você").assertIsDisplayed()

        // Avatar planet / seal with default initial "F"
        composeRule.onNodeWithTag("fio-profile-avatar").assertIsDisplayed()
        composeRule.onNodeWithText("F").assertIsDisplayed()

        // Unconfigured placeholders
        composeRule.onNodeWithText("Seu espaço no Fio").assertIsDisplayed()
        composeRule.onNodeWithText("Seu espaço ainda não foi configurado.").assertIsDisplayed()

        // Space card and metric 0
        composeRule.onNodeWithTag("fio-profile-space-card").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-profile-metric-total").assertIsDisplayed()
        composeRule.onNodeWithText("0").assertIsDisplayed()

        // Complete space button has >= 48dp height
        composeRule.onNodeWithTag("fio-profile-edit-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(editClicked)
    }

    @Test
    fun profileScreenConfiguredShowsNameEmailAndMetrics() {
        var editClicked = false
        val entries = listOf(
            createEntry("e-1"),
            createEntry("e-2", isPinned = true),
            createEntry("e-3", isFavorite = true),
            createEntry("e-4", isFavorite = true, lockedUntil = Instant.parse("2026-12-31T00:00:00Z")),
            createEntry("e-5", expiresAt = Instant.parse("2026-07-01T00:00:00Z")),
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ProfileScreen(
                    state = FioUiState(entries = entries),
                    profile = sampleProfile,
                    padding = PaddingValues(0.dp),
                    onEditProfile = { editClicked = true },
                )
            }
        }

        // Avatar displays initials "HS"
        composeRule.onNodeWithTag("fio-profile-avatar").assertIsDisplayed()
        composeRule.onNodeWithText("HS").assertIsDisplayed()

        // Registration card displays profile info
        composeRule.onNodeWithText("Helena").assertIsDisplayed()
        composeRule.onNodeWithText("Silva").assertIsDisplayed()
        composeRule.onNodeWithText("helena@exemplo.com").assertIsDisplayed()

        // All 5 metric rows are present with accurate factual counts
        composeRule.onNodeWithTag("fio-profile-metric-total").assertIsDisplayed()
        composeRule.onNodeWithText("5").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-profile-metric-pinned").assertIsDisplayed()
        composeRule.onNodeWithText("1").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-profile-metric-favorites").assertIsDisplayed()
        composeRule.onNodeWithText("2").assertIsDisplayed()

        composeRule.onNodeWithTag("fio-profile-metric-locked").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-profile-metric-ephemeral").assertIsDisplayed()

        // Journey start date row
        composeRule.onNodeWithTag("fio-profile-metric-start-date").assertIsDisplayed()

        // Edit profile button with >= 48dp height
        composeRule.onNodeWithTag("fio-profile-edit-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(editClicked)
    }

    @Test
    fun profileScreenZeroMetricsHidesConditionalRows() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ProfileScreen(
                    state = FioUiState(entries = emptyList()),
                    profile = sampleProfile,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        // Total memories is always visible
        composeRule.onNodeWithTag("fio-profile-metric-total").assertIsDisplayed()

        // Conditional rows are hidden to prevent gamification / empty-counter noise (Invariant I-08)
        composeRule.onNodeWithTag("fio-profile-metric-pinned").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-profile-metric-favorites").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-profile-metric-locked").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-profile-metric-ephemeral").assertDoesNotExist()
    }

    @Test
    fun profileScreenCosmicThemeRendersCosmicTypography() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ProfileScreen(
                    state = FioUiState(entries = emptyList()),
                    profile = sampleProfile,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        // Cosmic subtitle and branding
        composeRule.onNodeWithText("SEU OBSERVATÓRIO PESSOAL NO TEMPO").assertIsDisplayed()
        composeRule.onNodeWithText("Helena Silva").assertIsDisplayed()
        composeRule.onNodeWithText("helena@exemplo.com").assertIsDisplayed()

        // Edit button respects minimum touch target >= 48dp
        composeRule.onNodeWithTag("fio-profile-edit-button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun profileScreenSerenoThemeRendersOfficialQuoteCard() {
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ProfileScreen(
                    state = FioUiState(entries = emptyList()),
                    profile = sampleProfile,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        // Sereno quote card displays philosophical invariant copy
        composeRule.onNodeWithText("O tempo não é inimigo.").assertIsDisplayed()
        composeRule.onNodeWithText("É o guardião do que importa.").assertIsDisplayed()
        composeRule.onNodeWithText("SEU OBSERVATÓRIO PESSOAL NO TEMPO").assertDoesNotExist()
    }

    @Test
    fun profileScreenAvatarAndEditButtonSemanticsAnnounceAccurately() {
        // 1. Configured state
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ProfileScreen(
                    state = FioUiState(entries = emptyList()),
                    profile = sampleProfile,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-profile-avatar").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-profile-edit-button").assertIsDisplayed()

        // 2. Unconfigured state
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ProfileScreen(
                    state = FioUiState(entries = emptyList()),
                    profile = null,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-profile-avatar").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-profile-edit-button").assertIsDisplayed()
    }

    @Test
    fun profileScreenTalkBackSemanticsAllMetricRowsUnderSerenoTheme() {
        val entries = listOf(
            createEntry("e-1"),
            createEntry("e-2", isPinned = true),
            createEntry("e-3", isFavorite = true),
            createEntry("e-4", isFavorite = true, lockedUntil = Instant.parse("2026-12-31T00:00:00Z"), expiresAt = Instant.parse("2026-07-01T00:00:00Z")),
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ProfileScreen(
                    state = FioUiState(entries = entries),
                    profile = sampleProfile,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        // Title and Avatar TalkBack
        composeRule.onNodeWithContentDescription("Tela Você").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(profileAvatarDescription(true, sampleProfile.fullName))
            .assertIsDisplayed()

        // Edit button TalkBack and touch target >= 48dp
        composeRule.onNodeWithContentDescription(profileEditButtonDescription(true))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)

        // Metrics TalkBack
        composeRule.onNodeWithContentDescription(profileTotalEntriesDescription(4))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(profilePinnedEntriesDescription(1))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(profileFavoriteEntriesDescription(2))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(profileLockedEntriesDescription(1))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(profileEphemeralEntriesDescription(1))
            .assertIsDisplayed()
    }

    @Test
    fun profileScreenCosmicThemeTalkBackSemanticsAndAllMetrics() {
        val entries = listOf(
            createEntry("e-1"),
            createEntry("e-2", isPinned = true),
            createEntry("e-3", isFavorite = true),
            createEntry("e-4", isFavorite = true, lockedUntil = Instant.parse("2026-12-31T00:00:00Z"), expiresAt = Instant.parse("2026-07-01T00:00:00Z")),
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ProfileScreen(
                    state = FioUiState(entries = entries),
                    profile = sampleProfile,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        // Title and Cosmic Branding
        composeRule.onNodeWithContentDescription("Tela Você").assertIsDisplayed()
        composeRule.onNodeWithText("SEU OBSERVATÓRIO PESSOAL NO TEMPO").assertIsDisplayed()

        // Avatar TalkBack
        composeRule.onNodeWithContentDescription(profileAvatarDescription(true, sampleProfile.fullName))
            .assertIsDisplayed()

        // Metrics TalkBack under Cosmic
        composeRule.onNodeWithContentDescription(profileTotalEntriesDescription(4))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(profilePinnedEntriesDescription(1))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(profileFavoriteEntriesDescription(2))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(profileLockedEntriesDescription(1))
            .assertIsDisplayed()
        composeRule.onNodeWithContentDescription(profileEphemeralEntriesDescription(1))
            .assertIsDisplayed()

        // Edit button TalkBack with >= 48dp
        composeRule.onNodeWithContentDescription(profileEditButtonDescription(true))
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun profileScreenUnconfiguredTalkBackSemanticsUnderSerenoAndCosmic() {
        // 1. Sereno Unconfigured
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ProfileScreen(
                    state = FioUiState(entries = emptyList()),
                    profile = null,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        val unconfiguredAvatar = profileAvatarDescription(false, null)
        val unconfiguredButton = profileEditButtonDescription(false)

        composeRule.onNodeWithContentDescription(unconfiguredAvatar).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(unconfiguredButton)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription(profileTotalEntriesDescription(0))
            .assertIsDisplayed()

        // 2. Cosmic Unconfigured
        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.CEU_NOTURNO) {
                ProfileScreen(
                    state = FioUiState(entries = emptyList()),
                    profile = null,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        composeRule.onNodeWithContentDescription(unconfiguredAvatar).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(unconfiguredButton)
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
        composeRule.onNodeWithContentDescription(profileTotalEntriesDescription(0))
            .assertIsDisplayed()
    }

    @Test
    fun profileScreenPartialProfileFirstNameOnlyOmitsLastNameAndEmail() {
        val partialProfile = UserProfile(
            firstName = "Clarice",
            lastName = "",
            email = "",
            createdAt = Instant.parse("2026-02-01T12:00:00Z"),
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ProfileScreen(
                    state = FioUiState(entries = emptyList()),
                    profile = partialProfile,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        // First name and initial "C" are displayed
        composeRule.onNodeWithText("Clarice").assertIsDisplayed()
        composeRule.onNodeWithText("C").assertIsDisplayed()

        // Missing fields are omitted
        composeRule.onNodeWithText("Sobrenome").assertDoesNotExist()
        composeRule.onNodeWithText("E-mail").assertDoesNotExist()
    }

    @Test
    fun profileScreenPartialProfileWithFirstAndLastNameOmitsEmail() {
        val partialProfile = UserProfile(
            firstName = "Clarice",
            lastName = "Lispector",
            email = "",
            createdAt = Instant.parse("2026-02-01T12:00:00Z"),
        )

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ProfileScreen(
                    state = FioUiState(entries = emptyList()),
                    profile = partialProfile,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        composeRule.onNodeWithText("Clarice").assertIsDisplayed()
        composeRule.onNodeWithText("Lispector").assertIsDisplayed()
        composeRule.onNodeWithText("CL").assertIsDisplayed()
        composeRule.onNodeWithText("E-mail").assertDoesNotExist()
    }

    @Test
    fun profileScreenSingleMetricCategoryLockedOnlyExposesOnlyActiveCategory() {
        val futureLock = Instant.now().plusSeconds(86400 * 30)
        val entries = listOf(createEntry("e-locked", lockedUntil = futureLock))

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ProfileScreen(
                    state = FioUiState(entries = entries),
                    profile = sampleProfile,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-profile-metric-total").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-profile-metric-locked").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-profile-metric-pinned").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-profile-metric-favorites").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-profile-metric-ephemeral").assertDoesNotExist()
    }

    @Test
    fun profileScreenSingleMetricCategoryEphemeralOnlyExposesOnlyActiveCategory() {
        val futureExpiry = Instant.now().plusSeconds(86400 * 7)
        val entries = listOf(createEntry("e-ephemeral", expiresAt = futureExpiry))

        composeRule.setContent {
            FioTheme(visualTheme = FioVisualTheme.SERENO) {
                ProfileScreen(
                    state = FioUiState(entries = entries),
                    profile = sampleProfile,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-profile-metric-total").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-profile-metric-ephemeral").assertIsDisplayed()
        composeRule.onNodeWithTag("fio-profile-metric-pinned").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-profile-metric-favorites").assertDoesNotExist()
        composeRule.onNodeWithTag("fio-profile-metric-locked").assertDoesNotExist()
    }

    @Test
    fun profileScreenStartDateOmittedWhenProfileUnconfigured() {
        composeRule.setContent {
            FioTheme {
                ProfileScreen(
                    state = FioUiState(entries = emptyList()),
                    profile = null,
                    padding = PaddingValues(0.dp),
                    onEditProfile = {},
                )
            }
        }

        composeRule.onNodeWithTag("fio-profile-metric-start-date").assertDoesNotExist()
    }
}


