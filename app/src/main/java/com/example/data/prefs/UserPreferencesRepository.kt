package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.mascot.MascotKind
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kuyogDataStore: DataStore<Preferences> by preferencesDataStore(name = "kuyog_preferences")

enum class AppLanguage(val label: String, val localeTag: String) {
    ENGLISH("English", "en-US"),
    BISAYA("Bisaya", "ceb-PH"),
    TAGALOG("Tagalog", "fil-PH")
}

typealias StudyLanguage = AppLanguage

enum class VoiceGender(val label: String, val profileName: String) {
    FEMALE("Female", "Equinox"),
    MALE("Male", "Eris")
}

enum class SearchScope(val label: String, val adminLevel: Int, val safetyCapMeters: Int) {
    CITY("City", 6, 8_000),
    PROVINCE("Province", 4, 45_000),
    REGION("Region", 3, 120_000)
}

data class UserPreferences(
    val activeUserId: String? = null,
    val rememberSession: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val selectedMascot: MascotKind = MascotKind.KUYO,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val reduceMotion: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val autoSpeak: Boolean = false,
    val soundMuted: Boolean = false,
    val demoMode: Boolean = false,
    val optionalGeminiApiKey: String = "",
    val goalName: String = "Balanced Living & Wellness",
    val dailyCalorieGoal: Int = 2000,
    val dailyHydrationMlGoal: Int = 2000,
    val defaultSearchScope: SearchScope = SearchScope.CITY
) {
    val studyLanguage: AppLanguage get() = appLanguage
}

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val REMEMBER_SESSION = booleanPreferencesKey("remember_session")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SELECTED_MASCOT = stringPreferencesKey("selected_mascot")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val LEGACY_STUDY_LANGUAGE = stringPreferencesKey("study_language")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val SOUND_MUTED = booleanPreferencesKey("sound_muted")
        val DEMO_MODE = booleanPreferencesKey("demo_mode")
        val OPTIONAL_GEMINI_KEY = stringPreferencesKey("optional_gemini_key")
        val GOAL_NAME = stringPreferencesKey("goal_name")
        val DAILY_CALORIE_GOAL = intPreferencesKey("daily_calorie_goal")
        val DAILY_HYDRATION_GOAL = intPreferencesKey("daily_hydration_goal")
        val DEFAULT_SEARCH_SCOPE = stringPreferencesKey("default_search_scope")
    }

    val preferences: Flow<UserPreferences> = context.kuyogDataStore.data.map { prefs ->
        val resolvedLangStr = prefs[Keys.APP_LANGUAGE] ?: prefs[Keys.LEGACY_STUDY_LANGUAGE]
        val resolvedLang = resolvedLangStr?.let {
            runCatching { AppLanguage.valueOf(it) }.getOrNull()
        } ?: AppLanguage.ENGLISH

        val resolvedScope = prefs[Keys.DEFAULT_SEARCH_SCOPE]?.let {
            runCatching { SearchScope.valueOf(it) }.getOrNull()
        } ?: SearchScope.CITY

        UserPreferences(
            activeUserId = prefs[Keys.ACTIVE_USER_ID],
            rememberSession = prefs[Keys.REMEMBER_SESSION] ?: true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            selectedMascot = prefs[Keys.SELECTED_MASCOT]?.let {
                runCatching { MascotKind.valueOf(it) }.getOrNull()
            } ?: MascotKind.KUYO,
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.SYSTEM,
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
            appLanguage = resolvedLang,
            voiceGender = prefs[Keys.VOICE_GENDER]?.let {
                runCatching { VoiceGender.valueOf(it) }.getOrNull()
            } ?: VoiceGender.FEMALE,
            autoSpeak = prefs[Keys.AUTO_SPEAK] ?: false,
            soundMuted = prefs[Keys.SOUND_MUTED] ?: false,
            demoMode = prefs[Keys.DEMO_MODE] ?: false,
            optionalGeminiApiKey = prefs[Keys.OPTIONAL_GEMINI_KEY] ?: "",
            goalName = prefs[Keys.GOAL_NAME] ?: "Balanced Living & Wellness",
            dailyCalorieGoal = prefs[Keys.DAILY_CALORIE_GOAL] ?: 2000,
            dailyHydrationMlGoal = prefs[Keys.DAILY_HYDRATION_GOAL] ?: 2000,
            defaultSearchScope = resolvedScope
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean, mascot: MascotKind? = null) {
        context.kuyogDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
            if (mascot != null) {
                prefs[Keys.SELECTED_MASCOT] = mascot.name
                prefs[Keys.VOICE_GENDER] = if (mascot == MascotKind.KUYO) VoiceGender.FEMALE.name else VoiceGender.MALE.name
            }
        }
    }

    suspend fun setSession(userId: String?, remember: Boolean) {
        context.kuyogDataStore.edit { prefs ->
            if (userId == null) {
                prefs.remove(Keys.ACTIVE_USER_ID)
            } else {
                prefs[Keys.ACTIVE_USER_ID] = userId
            }
            prefs[Keys.REMEMBER_SESSION] = remember
        }
    }

    suspend fun clearSessionOnly() {
        context.kuyogDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_USER_ID)
        }
    }

    suspend fun setSelectedMascot(mascot: MascotKind) {
        context.kuyogDataStore.edit { prefs ->
            prefs[Keys.SELECTED_MASCOT] = mascot.name
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.kuyogDataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.kuyogDataStore.edit { prefs -> prefs[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.kuyogDataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.name
            prefs.remove(Keys.LEGACY_STUDY_LANGUAGE)
        }
    }

    suspend fun setStudyLanguage(language: AppLanguage) = setAppLanguage(language)

    suspend fun setDefaultSearchScope(scope: SearchScope) {
        context.kuyogDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_SEARCH_SCOPE] = scope.name
        }
    }

    suspend fun setVoiceGender(gender: VoiceGender) {
        context.kuyogDataStore.edit { prefs -> prefs[Keys.VOICE_GENDER] = gender.name }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.kuyogDataStore.edit { prefs -> prefs[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setSoundMuted(muted: Boolean) {
        context.kuyogDataStore.edit { prefs -> prefs[Keys.SOUND_MUTED] = muted }
    }

    suspend fun setDemoMode(enabled: Boolean) {
        context.kuyogDataStore.edit { prefs -> prefs[Keys.DEMO_MODE] = enabled }
    }

    suspend fun setOptionalGeminiApiKey(key: String) {
        context.kuyogDataStore.edit { prefs ->
            val trimmed = key.trim()
            if (trimmed.isEmpty()) prefs.remove(Keys.OPTIONAL_GEMINI_KEY)
            else prefs[Keys.OPTIONAL_GEMINI_KEY] = trimmed
        }
    }

    suspend fun updateGoals(goalName: String, calories: Int, hydrationMl: Int) {
        context.kuyogDataStore.edit { prefs ->
            prefs[Keys.GOAL_NAME] = goalName.ifBlank { "Balanced Living & Wellness" }
            prefs[Keys.DAILY_CALORIE_GOAL] = calories.coerceIn(800, 6000)
            prefs[Keys.DAILY_HYDRATION_GOAL] = hydrationMl.coerceIn(500, 6000)
        }
    }

    suspend fun resetAllPreferences() {
        context.kuyogDataStore.edit { it.clear() }
    }
}
