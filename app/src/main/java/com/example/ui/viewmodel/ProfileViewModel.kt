package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ProfilePreferencesRepository
import com.example.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val profileRepository: ProfilePreferencesRepository? = null
) : ViewModel() {

    private val _userProfile = MutableStateFlow(UserProfile())
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    init {
        profileRepository?.let { repo ->
            viewModelScope.launch {
                repo.userProfileFlow.collect { saved ->
                    _userProfile.value = saved
                }
            }
        }
    }

    private fun updateAndPersist(transform: (UserProfile) -> UserProfile) {
        _userProfile.update(transform)
        profileRepository?.let { repo ->
            viewModelScope.launch {
                repo.updateProfile(transform)
            }
        }
    }

    fun togglePeanuts(avoid: Boolean) = updateAndPersist { it.copy(avoidPeanuts = avoid) }
    fun toggleGluten(avoid: Boolean) = updateAndPersist { it.copy(avoidGluten = avoid) }
    fun toggleDairy(avoid: Boolean) = updateAndPersist { it.copy(avoidDairy = avoid) }
    fun toggleSoy(avoid: Boolean) = updateAndPersist { it.copy(avoidSoy = avoid) }
    fun toggleEggs(avoid: Boolean) = updateAndPersist { it.copy(avoidEggs = avoid) }
    fun toggleFish(avoid: Boolean) = updateAndPersist { it.copy(avoidFish = avoid) }
    fun toggleShellfish(avoid: Boolean) = updateAndPersist { it.copy(avoidShellfish = avoid) }
    fun toggleTreeNuts(avoid: Boolean) = updateAndPersist { it.copy(avoidTreeNuts = avoid) }

    fun toggleVegan(enabled: Boolean) = updateAndPersist {
        it.copy(isVegan = enabled, isVegetarian = if (enabled) false else it.isVegetarian)
    }

    fun toggleVegetarian(enabled: Boolean) = updateAndPersist {
        it.copy(isVegetarian = enabled, isVegan = if (enabled) false else it.isVegan)
    }

    fun toggleStrictMashbuh(strict: Boolean) = updateAndPersist {
        it.copy(strictMashbuhAsHaram = strict)
    }

    fun toggleVibration(enabled: Boolean) = updateAndPersist {
        it.copy(vibrationOnScan = enabled)
    }

    fun toggleSound(enabled: Boolean) = updateAndPersist {
        it.copy(soundOnScan = enabled)
    }

    fun toggleOfflinePriority(enabled: Boolean) = updateAndPersist {
        it.copy(offlinePriority = enabled)
    }

    fun toggleHighContrast(enabled: Boolean) = updateAndPersist {
        it.copy(highContrastVerdict = enabled)
    }

    fun changeFiqhSchool(school: String) = updateAndPersist {
        it.copy(fiqhSchool = school)
    }

    fun enableAllCommonAllergens() = updateAndPersist {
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

    fun clearAllAllergens() = updateAndPersist {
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

    fun resetToDefaults() = updateAndPersist {
        UserProfile()
    }

    class Factory(
        private val profileRepository: ProfilePreferencesRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProfileViewModel(profileRepository) as T
        }
    }
}
