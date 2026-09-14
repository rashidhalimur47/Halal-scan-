package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ProfileViewModel : ViewModel() {

    private val _userProfile = MutableStateFlow(UserProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    fun togglePeanuts(avoid: Boolean) = _userProfile.update { it.copy(avoidPeanuts = avoid) }
    fun toggleGluten(avoid: Boolean) = _userProfile.update { it.copy(avoidGluten = avoid) }
    fun toggleDairy(avoid: Boolean) = _userProfile.update { it.copy(avoidDairy = avoid) }
    fun toggleSoy(avoid: Boolean) = _userProfile.update { it.copy(avoidSoy = avoid) }
    fun toggleEggs(avoid: Boolean) = _userProfile.update { it.copy(avoidEggs = avoid) }
    fun toggleFish(avoid: Boolean) = _userProfile.update { it.copy(avoidFish = avoid) }
    fun toggleShellfish(avoid: Boolean) = _userProfile.update { it.copy(avoidShellfish = avoid) }
    fun toggleTreeNuts(avoid: Boolean) = _userProfile.update { it.copy(avoidTreeNuts = avoid) }

    fun toggleVegan(enabled: Boolean) = _userProfile.update {
        it.copy(isVegan = enabled, isVegetarian = if (enabled) false else it.isVegetarian)
    }

    fun toggleVegetarian(enabled: Boolean) = _userProfile.update {
        it.copy(isVegetarian = enabled, isVegan = if (enabled) false else it.isVegan)
    }

    fun toggleStrictMashbuh(strict: Boolean) = _userProfile.update {
        it.copy(strictMashbuhAsHaram = strict)
    }

    fun toggleVibration(enabled: Boolean) = _userProfile.update {
        it.copy(vibrationOnScan = enabled)
    }

    fun toggleSound(enabled: Boolean) = _userProfile.update {
        it.copy(soundOnScan = enabled)
    }

    fun toggleOfflinePriority(enabled: Boolean) = _userProfile.update {
        it.copy(offlinePriority = enabled)
    }

    fun toggleHighContrast(enabled: Boolean) = _userProfile.update {
        it.copy(highContrastVerdict = enabled)
    }

    fun changeFiqhSchool(school: String) = _userProfile.update {
        it.copy(fiqhSchool = school)
    }

    fun enableAllCommonAllergens() = _userProfile.update {
        it.copy(
            avoidPeanuts = true,
            avoidGluten = true,
            avoidDairy = true,
            avoidSoy = true,
            avoidEggs = true,
            avoidFish = true,
            avoidShellfish = true,
            avoidTreeNuts = true
        )
    }

    fun clearAllAllergens() = _userProfile.update {
        it.copy(
            avoidPeanuts = false,
            avoidGluten = false,
            avoidDairy = false,
            avoidSoy = false,
            avoidEggs = false,
            avoidFish = false,
            avoidShellfish = false,
            avoidTreeNuts = false
        )
    }

    fun resetToDefaults() = _userProfile.update {
        UserProfile()
    }

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProfileViewModel() as T
        }
    }
}
