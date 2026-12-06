package com.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AuthResult
import com.example.data.local.LocalDataRepository
import com.example.data.local.LocalUserEntity
import com.example.data.local.StorageCounts
import com.example.data.prefs.AppLanguage
import com.example.data.prefs.SearchScope
import com.example.data.prefs.StudyLanguage
import com.example.data.prefs.UserPreferences
import com.example.data.prefs.VoiceGender
import com.example.ui.mascot.MascotKind
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class LaunchDestination {
    ONBOARDING,
    SIGN_IN,
    HOME
}

class AppViewModel(private val container: KuyogAppContainer) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = container.prefsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    private val _currentUser = MutableStateFlow<LocalUserEntity?>(null)
    val currentUser: StateFlow<LocalUserEntity?> = _currentUser.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _preloadProgress = MutableStateFlow(0f)
    val preloadProgress: StateFlow<Float> = _preloadProgress.asStateFlow()

    private val _launchDestination = MutableStateFlow<LaunchDestination?>(null)
    val launchDestination: StateFlow<LaunchDestination?> = _launchDestination.asStateFlow()

    val isSpeaking: StateFlow<Boolean> = container.voiceController.isSpeaking

    @OptIn(ExperimentalCoroutinesApi::class)
    val storageCounts: StateFlow<StorageCounts> = _currentUser
        .flatMapLatest { user ->
            container.localRepo.observeStorageCounts(user?.id ?: LocalDataRepository.GUEST_USER_ID)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StorageCounts())

    init {
        viewModelScope.launch {
            preferences.collect { prefs ->
                container.voiceController.updateSettings(prefs.studyLanguage, prefs.voiceGender)
            }
        }
    }

    fun runSplashPreload() {
        if (_launchDestination.value != null) return
        viewModelScope.launch {
            _preloadProgress.value = 0.2f
            val prefs = withContext(Dispatchers.IO) {
                container.prefsRepo.preferences.first()
            }
            _preloadProgress.value = 0.55f
            val activeId = prefs.activeUserId
            val restoredUser = withContext(Dispatchers.IO) {
                container.localRepo.ensureGuestUser()
                if (activeId != null && prefs.rememberSession) {
                    container.localRepo.getUserById(activeId)
                } else {
                    null
                }
            }
            _currentUser.value = restoredUser
            _preloadProgress.value = 1f

            _launchDestination.value = when {
                !prefs.onboardingCompleted -> LaunchDestination.ONBOARDING
                restoredUser == null -> LaunchDestination.SIGN_IN
                else -> LaunchDestination.HOME
            }
        }
    }

    fun completeOnboarding(selectedMascot: MascotKind, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            container.prefsRepo.setOnboardingCompleted(completed = true, mascot = selectedMascot)
            val hasSession = _currentUser.value != null
            onDone(hasSession)
        }
    }

    fun signIn(login: String, password: String, rememberMe: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            when (val res = container.localRepo.signInLocal(login, password)) {
                is AuthResult.Success -> {
                    _currentUser.value = res.user
                    container.prefsRepo.setSession(res.user.id, rememberMe)
                    onSuccess()
                }
                is AuthResult.Error -> {
                    _authError.value = res.message
                }
            }
            _authBusy.value = false
        }
    }

    fun register(
        login: String,
        displayName: String,
        password: String,
        rememberMe: Boolean,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            when (val res = container.localRepo.registerLocal(login, displayName, password)) {
                is AuthResult.Success -> {
                    _currentUser.value = res.user
                    container.prefsRepo.setSession(res.user.id, rememberMe)
                    onSuccess()
                }
                is AuthResult.Error -> {
                    _authError.value = res.message
                }
            }
            _authBusy.value = false
        }
    }

    fun continueAsGuest(onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authBusy.value = true
            _authError.value = null
            val guest = container.localRepo.ensureGuestUser()
            _currentUser.value = guest
            container.prefsRepo.setSession(guest.id, true)
            _authBusy.value = false
            onSuccess()
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun logOut(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            container.voiceController.stop()
            container.prefsRepo.clearSessionOnly()
            _currentUser.value = null
            onLoggedOut()
        }
    }

    fun deleteAllUserData(onDeleted: () -> Unit) {
        viewModelScope.launch {
            container.voiceController.stop()
            val ownerId = _currentUser.value?.id ?: LocalDataRepository.GUEST_USER_ID
            container.localRepo.deleteAccountAndData(ownerId)
            container.prefsRepo.resetAllPreferences()
            _currentUser.value = null
            onDeleted()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            val ownerId = activeOwnerId()
            container.localRepo.clearHistoryForUser(ownerId)
        }
    }

    fun speak(text: String) = container.voiceController.speak(text)
    fun stopSpeaking() = container.voiceController.stop()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.prefsRepo.setThemeMode(mode) }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { container.prefsRepo.setReduceMotion(enabled) }
    }

    fun setMascot(kind: MascotKind) {
        viewModelScope.launch { container.prefsRepo.setSelectedMascot(kind) }
    }

    fun setVoiceGender(gender: VoiceGender) {
        viewModelScope.launch { container.prefsRepo.setVoiceGender(gender) }
    }

    fun setAppLanguage(lang: AppLanguage) {
        viewModelScope.launch { container.prefsRepo.setAppLanguage(lang) }
    }

    fun setStudyLanguage(lang: AppLanguage) = setAppLanguage(lang)

    fun setDefaultSearchScope(scope: SearchScope) {
        viewModelScope.launch { container.prefsRepo.setDefaultSearchScope(scope) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { container.prefsRepo.setAutoSpeak(enabled) }
    }

    fun setSoundMuted(muted: Boolean) {
        viewModelScope.launch { container.prefsRepo.setSoundMuted(muted) }
    }

    fun setDemoMode(enabled: Boolean) {
        viewModelScope.launch { container.prefsRepo.setDemoMode(enabled) }
    }

    fun saveOptionalApiKey(key: String) {
        viewModelScope.launch { container.prefsRepo.setOptionalGeminiApiKey(key) }
    }

    fun updateProfileAndGoals(displayName: String, goalName: String, calories: Int, hydrationMl: Int) {
        viewModelScope.launch {
            val uid = _currentUser.value?.id
            if (uid != null && uid != LocalDataRepository.GUEST_USER_ID && displayName.isNotBlank()) {
                container.localRepo.updateDisplayName(uid, displayName)
                _currentUser.value = container.localRepo.getUserById(uid)
            }
            container.prefsRepo.updateGoals(goalName, calories, hydrationMl)
        }
    }

    fun activeOwnerId(): String = _currentUser.value?.id ?: LocalDataRepository.GUEST_USER_ID

    companion object {
        fun factory(container: KuyogAppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AppViewModel(container) as T
                }
            }
    }
}
