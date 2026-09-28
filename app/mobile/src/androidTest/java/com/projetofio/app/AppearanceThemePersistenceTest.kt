package com.projetofio.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.projetofio.app.ui.theme.AppearanceThemeStore
import com.projetofio.app.ui.theme.FioVisualTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppearanceThemePersistenceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @After
    fun clearPreference() {
        context.getSharedPreferences(AppearanceThemeStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun selectedThemePersistsAcrossStoreInstances() {
        AppearanceThemeStore(context).save(FioVisualTheme.CEU_NOTURNO)

        assertEquals(FioVisualTheme.CEU_NOTURNO, AppearanceThemeStore(context).load())
    }

    @Test
    fun defaultThemeIsSerenoWhenNoPreferenceSaved() {
        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore(context).load())
    }

    @Test
    fun unknownPreferenceFallsBackSafelyToSereno() {
        context.getSharedPreferences(AppearanceThemeStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(AppearanceThemeStore.THEME_KEY, "NON_EXISTENT_THEME")
            .commit()

        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore(context).load())
    }

    @Test
    fun savingSerenoExplicitlyPersistsSereno() {
        AppearanceThemeStore(context).save(FioVisualTheme.SERENO)

        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore(context).load())
    }

    @Test
    fun rawPreferencesKeyMatchesContract() {
        val store = AppearanceThemeStore(context)
        store.save(FioVisualTheme.CEU_NOTURNO)

        val prefs = context.getSharedPreferences(AppearanceThemeStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        assertEquals(
            "CEU_NOTURNO",
            prefs.getString(AppearanceThemeStore.THEME_KEY, null),
        )

        store.save(FioVisualTheme.SERENO)
        assertEquals(
            "SERENO",
            prefs.getString(AppearanceThemeStore.THEME_KEY, null),
        )
    }

    @Test
    fun roundTripSwitchingBetweenBothThemesMultipleTimes() {
        val store1 = AppearanceThemeStore(context)
        store1.save(FioVisualTheme.CEU_NOTURNO)
        assertEquals(FioVisualTheme.CEU_NOTURNO, AppearanceThemeStore(context).load())

        val store2 = AppearanceThemeStore(context)
        store2.save(FioVisualTheme.SERENO)
        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore(context).load())

        val store3 = AppearanceThemeStore(context)
        store3.save(FioVisualTheme.CEU_NOTURNO)
        assertEquals(FioVisualTheme.CEU_NOTURNO, AppearanceThemeStore(context).load())
    }

    @Test
    fun emptyOrBlankRawStringFallsBackToSereno() {
        val prefs = context.getSharedPreferences(AppearanceThemeStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(AppearanceThemeStore.THEME_KEY, "").commit()
        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore(context).load())

        prefs.edit().putString(AppearanceThemeStore.THEME_KEY, "   ").commit()
        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore(context).load())
    }

    @Test
    fun caseSensitivityEnforcedGracefully() {
        val prefs = context.getSharedPreferences(AppearanceThemeStore.PREFERENCES_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(AppearanceThemeStore.THEME_KEY, "ceu_noturno").commit()
        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore(context).load())

        prefs.edit().putString(AppearanceThemeStore.THEME_KEY, "sereno").commit()
        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore(context).load())
    }

    @Test
    fun decodeDirectFunctionMatchesExactEnumValues() {
        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore.decode(null))
        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore.decode(""))
        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore.decode("UNKNOWN_THEME"))
        assertEquals(FioVisualTheme.SERENO, AppearanceThemeStore.decode(FioVisualTheme.SERENO.name))
        assertEquals(FioVisualTheme.CEU_NOTURNO, AppearanceThemeStore.decode(FioVisualTheme.CEU_NOTURNO.name))
    }
}

