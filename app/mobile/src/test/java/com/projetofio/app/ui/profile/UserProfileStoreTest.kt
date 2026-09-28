package com.projetofio.app.ui.profile

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class UserProfileStoreTest {
    private lateinit var context: Context
    private lateinit var store: UserProfileStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("fio_user_profile", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        store = UserProfileStore(context)
    }

    @Test
    fun loadProfileReturnsNullWhenNoProfileStored() {
        assertNull(store.loadProfile())
        assertFalse(store.isConfigured())
        assertFalse(store.hasSeenOnboarding())
    }

    @Test
    fun saveProfileAndLoadProfileRoundTrip() {
        val createdAt = Instant.parse("2026-05-10T14:30:00Z")
        val profile = UserProfile(
            firstName = "  Pedro  ",
            lastName = "  Garcia  ",
            email = "  pedro@fio.app  ",
            createdAt = createdAt,
        )

        store.saveProfile(profile)

        val freshStore = UserProfileStore(context)
        val loaded = freshStore.loadProfile()
        assertNotNull(loaded)
        assertEquals("Pedro", loaded?.firstName)
        assertEquals("Garcia", loaded?.lastName)
        assertEquals("pedro@fio.app", loaded?.email)
        assertEquals(createdAt.toEpochMilli(), loaded?.createdAt?.toEpochMilli())
        assertTrue(freshStore.isConfigured())
    }

    @Test
    fun isConfiguredReturnsTrueOnlyWhenFirstNameIsNonBlank() {
        assertFalse(store.isConfigured())

        store.saveProfile(UserProfile(firstName = "   ", lastName = "Silva", email = "silva@fio.app"))
        assertFalse(store.isConfigured())

        store.saveProfile(UserProfile(firstName = "Mariana", lastName = "", email = ""))
        assertTrue(store.isConfigured())
    }

    @Test
    fun hasSeenOnboardingAndSetOnboardingSeenRoundTrip() {
        assertFalse(store.hasSeenOnboarding())

        store.setOnboardingSeen()

        val freshStore = UserProfileStore(context)
        assertTrue(freshStore.hasSeenOnboarding())
    }

    @Test
    fun userProfileCalculatesFullNameAndInitialsCorrectly() {
        val full = UserProfile("Pedro", "Garcia", "p@fio.app")
        assertEquals("Pedro Garcia", full.fullName)
        assertEquals("PG", full.initials)

        val firstOnly = UserProfile("Mariana", "", "m@fio.app")
        assertEquals("Mariana", firstOnly.fullName)
        assertEquals("M", firstOnly.initials)

        val lowerCase = UserProfile("clara", "nuvens", "c@fio.app")
        assertEquals("clara nuvens", lowerCase.fullName)
        assertEquals("CN", lowerCase.initials)

        val empty = UserProfile("   ", "   ", "")
        assertEquals("F", empty.initials)
    }

    @Test
    fun userProfilePreservesOriginalCreatedAtOnUpdate() {
        val originalInstant = Instant.parse("2026-01-01T00:00:00Z")
        val initial = UserProfile("Pedro", "G.", "pedro@fio.app", createdAt = originalInstant)
        store.saveProfile(initial)

        val loaded = store.loadProfile()
        assertNotNull(loaded)

        val updated = loaded!!.copy(lastName = "Garcia")
        store.saveProfile(updated)

        val reloaded = store.loadProfile()
        assertEquals("Pedro Garcia", reloaded?.fullName)
        assertEquals(originalInstant.toEpochMilli(), reloaded?.createdAt?.toEpochMilli())
    }
}
