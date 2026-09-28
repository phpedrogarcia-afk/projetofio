package com.projetofio.app.ui.theme

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class AppearanceThemeStoreTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()

    @After
    fun tearDown() {
        context.getSharedPreferences(AppearanceThemeStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun onlyTheApprovedThemesCanBeDecoded() {
        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore.decode(null))
        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore.decode("unknown"))
        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore.decode(FioVisualTheme.SERENO.name))
        assertEquals(FioVisualTheme.CEU_NOTURNO, AppearanceThemeStore.decode(FioVisualTheme.CEU_NOTURNO.name))
    }

    @Test
    fun defaultsToSerenoWhenPreferencesAreEmpty() {
        val store = AppearanceThemeStore(context)
        assertEquals(FioVisualTheme.SERENO, store.load())
    }

    @Test
    fun roundTripsThemeSelectionAcrossInstances() {
        val firstInstance = AppearanceThemeStore(context)
        firstInstance.save(FioVisualTheme.CEU_NOTURNO)

        val secondInstance = AppearanceThemeStore(context)
        assertEquals(FioVisualTheme.CEU_NOTURNO, secondInstance.load())

        secondInstance.save(FioVisualTheme.SERENO)
        val thirdInstance = AppearanceThemeStore(context)
        assertEquals(FioVisualTheme.SERENO, thirdInstance.load())
    }

    @Test
    fun corruptedOrUnknownStringInPreferencesFallsBackToSerenoGracefully() {
        context.getSharedPreferences(AppearanceThemeStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(AppearanceThemeStore.THEME_KEY, "invalid_or_future_theme")
            .commit()

        val store = AppearanceThemeStore(context)
        assertEquals(FioVisualTheme.SERENO, store.load())
    }
}
