package com.projetofio.app.ui.profile

import android.content.Context
import java.time.Instant

data class UserProfile(
    val firstName: String,
    val lastName: String,
    val email: String,
    val createdAt: Instant = Instant.now(),
) {
    val fullName: String get() = if (lastName.isBlank()) firstName else "$firstName $lastName"
    val initials: String get() {
        val f = firstName.trim().take(1)
        val l = lastName.trim().take(1)
        return (f + l).uppercase().ifBlank { "F" }
    }
}

internal class UserProfileStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )

    fun loadProfile(): UserProfile? {
        val firstName = preferences.getString(KEY_FIRST_NAME, null) ?: return null
        val lastName = preferences.getString(KEY_LAST_NAME, "") ?: ""
        val email = preferences.getString(KEY_EMAIL, "") ?: ""
        val createdAtEpoch = preferences.getLong(KEY_CREATED_AT, 0L)
        val createdAt = if (createdAtEpoch > 0) Instant.ofEpochMilli(createdAtEpoch) else Instant.now()
        return UserProfile(firstName, lastName, email, createdAt)
    }

    fun saveProfile(profile: UserProfile) {
        preferences.edit()
            .putString(KEY_FIRST_NAME, profile.firstName.trim())
            .putString(KEY_LAST_NAME, profile.lastName.trim())
            .putString(KEY_EMAIL, profile.email.trim())
            .putLong(KEY_CREATED_AT, profile.createdAt.toEpochMilli())
            .commit()
    }

    fun isConfigured(): Boolean {
        return preferences.contains(KEY_FIRST_NAME) && !preferences.getString(KEY_FIRST_NAME, "").isNullOrBlank()
    }

    fun hasSeenOnboarding(): Boolean {
        return preferences.getBoolean(KEY_ONBOARDING_SEEN, false)
    }

    fun setOnboardingSeen() {
        preferences.edit().putBoolean(KEY_ONBOARDING_SEEN, true).apply()
    }

    companion object {
        private const val PREFERENCES_NAME = "fio_user_profile"
        private const val KEY_FIRST_NAME = "first_name"
        private const val KEY_LAST_NAME = "last_name"
        private const val KEY_EMAIL = "email"
        private const val KEY_CREATED_AT = "created_at"
        private const val KEY_ONBOARDING_SEEN = "onboarding_seen"
    }
}