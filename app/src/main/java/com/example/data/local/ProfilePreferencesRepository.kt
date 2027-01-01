package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userProfileDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_profile")

class ProfilePreferencesRepository(private val context: Context) {

    private object Keys {
        val AVOID_PEANUTS = booleanPreferencesKey("avoid_peanuts")
        val AVOID_GLUTEN = booleanPreferencesKey("avoid_gluten")
        val AVOID_DAIRY = booleanPreferencesKey("avoid_dairy")
        val AVOID_SOY = booleanPreferencesKey("avoid_soy")
        val AVOID_EGGS = booleanPreferencesKey("avoid_eggs")
        val AVOID_FISH = booleanPreferencesKey("avoid_fish")
        val AVOID_SHELLFISH = booleanPreferencesKey("avoid_shellfish")
        val AVOID_TREE_NUTS = booleanPreferencesKey("avoid_tree_nuts")
        val IS_VEGAN = booleanPreferencesKey("is_vegan")
        val IS_VEGETARIAN = booleanPreferencesKey("is_vegetarian")
        val STRICT_MASHBUH = booleanPreferencesKey("strict_mashbuh_as_haram")
        val VIBRATION_ON_SCAN = booleanPreferencesKey("vibration_on_scan")
        val SOUND_ON_SCAN = booleanPreferencesKey("sound_on_scan")
        val OFFLINE_PRIORITY = booleanPreferencesKey("offline_priority")
        val HIGH_CONTRAST_VERDICT = booleanPreferencesKey("high_contrast_verdict")
        val FIQH_SCHOOL = stringPreferencesKey("fiqh_school")
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
    }

    val userProfileFlow: Flow<UserProfile> = context.userProfileDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> mapFromPreferences(prefs) }

    suspend fun saveProfile(profile: UserProfile) {
        context.userProfileDataStore.edit { prefs ->
            writeToPreferences(prefs, profile)
        }
    }

    suspend fun updateProfile(transform: (UserProfile) -> UserProfile) {
        context.userProfileDataStore.edit { prefs ->
            val current = mapFromPreferences(prefs)
            writeToPreferences(prefs, transform(current))
        }
    }

    suspend fun resetToDefaults() {
        saveProfile(UserProfile())
    }

    private fun mapFromPreferences(prefs: Preferences): UserProfile {
        val defaults = UserProfile()
        return UserProfile(
            avoidPeanuts = prefs[Keys.AVOID_PEANUTS] ?: defaults.avoidPeanuts,
            avoidGluten = prefs[Keys.AVOID_GLUTEN] ?: defaults.avoidGluten,
            avoidDairy = prefs[Keys.AVOID_DAIRY] ?: defaults.avoidDairy,
            avoidSoy = prefs[Keys.AVOID_SOY] ?: defaults.avoidSoy,
            avoidEggs = prefs[Keys.AVOID_EGGS] ?: defaults.avoidEggs,
            avoidFish = prefs[Keys.AVOID_FISH] ?: defaults.avoidFish,
            avoidShellfish = prefs[Keys.AVOID_SHELLFISH] ?: defaults.avoidShellfish,
            avoidTreeNuts = prefs[Keys.AVOID_TREE_NUTS] ?: defaults.avoidTreeNuts,
            isVegan = prefs[Keys.IS_VEGAN] ?: defaults.isVegan,
            isVegetarian = prefs[Keys.IS_VEGETARIAN] ?: defaults.isVegetarian,
            strictMashbuhAsHaram = prefs[Keys.STRICT_MASHBUH] ?: defaults.strictMashbuhAsHaram,
            vibrationOnScan = prefs[Keys.VIBRATION_ON_SCAN] ?: defaults.vibrationOnScan,
            soundOnScan = prefs[Keys.SOUND_ON_SCAN] ?: defaults.soundOnScan,
            offlinePriority = prefs[Keys.OFFLINE_PRIORITY] ?: defaults.offlinePriority,
            highContrastVerdict = prefs[Keys.HIGH_CONTRAST_VERDICT] ?: defaults.highContrastVerdict,
            fiqhSchool = prefs[Keys.FIQH_SCHOOL] ?: defaults.fiqhSchool,
            isDarkMode = prefs[Keys.IS_DARK_MODE] ?: defaults.isDarkMode
        )
    }

    private fun writeToPreferences(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        profile: UserProfile
    ) {
        prefs[Keys.AVOID_PEANUTS] = profile.avoidPeanuts
        prefs[Keys.AVOID_GLUTEN] = profile.avoidGluten
        prefs[Keys.AVOID_DAIRY] = profile.avoidDairy
        prefs[Keys.AVOID_SOY] = profile.avoidSoy
        prefs[Keys.AVOID_EGGS] = profile.avoidEggs
        prefs[Keys.AVOID_FISH] = profile.avoidFish
        prefs[Keys.AVOID_SHELLFISH] = profile.avoidShellfish
        prefs[Keys.AVOID_TREE_NUTS] = profile.avoidTreeNuts
        prefs[Keys.IS_VEGAN] = profile.isVegan
        prefs[Keys.IS_VEGETARIAN] = profile.isVegetarian
        prefs[Keys.STRICT_MASHBUH] = profile.strictMashbuhAsHaram
        prefs[Keys.VIBRATION_ON_SCAN] = profile.vibrationOnScan
        prefs[Keys.SOUND_ON_SCAN] = profile.soundOnScan
        prefs[Keys.OFFLINE_PRIORITY] = profile.offlinePriority
        prefs[Keys.HIGH_CONTRAST_VERDICT] = profile.highContrastVerdict
        prefs[Keys.FIQH_SCHOOL] = profile.fiqhSchool
        prefs[Keys.IS_DARK_MODE] = profile.isDarkMode
    }
}
