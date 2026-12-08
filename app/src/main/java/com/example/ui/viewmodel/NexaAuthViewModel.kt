package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AuthRepository
import com.example.data.repository.UserProfile
import com.example.data.repository.UserProfileRepository
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "NexaAuthViewModel"

data class NexaAccountUiState(
    val isInitializing: Boolean = true,
    val isSigningIn: Boolean = false,
    val currentUser: FirebaseUser? = null,
    val profile: UserProfile? = null,
    val errorMessage: String? = null
) {
    val isSignedIn: Boolean
        get() = currentUser != null

    val isAdmin: Boolean
        get() = UserProfileRepository.isVerifiedAdminAccount(currentUser) ||
            (profile?.isAdminRole == true && profile.watermarkEnabled == false)

    val showNexaWatermark: Boolean
        get() = if (currentUser == null) {
            false
        } else {
            !isAdmin
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class NexaAuthViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = AuthRepository(application.applicationContext)
    private val userProfileRepository = UserProfileRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(
        NexaAccountUiState(
            isInitializing = authRepository.currentUser == null,
            currentUser = authRepository.currentUser
        )
    )
    val uiState: StateFlow<NexaAccountUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.authState
                .flatMapLatest { user ->
                    _uiState.value = _uiState.value.copy(
                        currentUser = user,
                        isInitializing = false,
                        errorMessage = if (user != null) null else _uiState.value.errorMessage
                    )
                    if (user == null) {
                        flowOf(null)
                    } else {
                        launch {
                            userProfileRepository.syncSignedInUserProfile(user)
                        }
                        userProfileRepository.observeUserProfile(user.uid)
                    }
                }
                .catch { error ->
                    val firestoreErr = userProfileRepository.resolveFirestoreException(error)
                    if (error is CancellationException && firestoreErr == null) {
                        throw error
                    }
                    Log.w(TAG, "Profile observer warning", firestoreErr ?: error)
                    _uiState.value = _uiState.value.copy(isInitializing = false)
                }
                .collect { profile ->
                    _uiState.value = _uiState.value.copy(
                        profile = profile,
                        isInitializing = false
                    )
                }
        }
    }

    fun trySilentSignIn(activityContext: Context) {
        if (authRepository.currentUser != null || _uiState.value.isSigningIn) {
            _uiState.value = _uiState.value.copy(isInitializing = false)
            return
        }
        viewModelScope.launch {
            authRepository.attemptSilentSignIn(activityContext)
            _uiState.value = _uiState.value.copy(isInitializing = false)
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        if (_uiState.value.isSigningIn) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSigningIn = true, errorMessage = null)
            val result = authRepository.signInWithGoogle(activityContext)
            result.onSuccess { user ->
                userProfileRepository.syncSignedInUserProfile(user)
                _uiState.value = _uiState.value.copy(
                    isSigningIn = false,
                    isInitializing = false,
                    currentUser = user,
                    errorMessage = null
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isSigningIn = false,
                    isInitializing = false,
                    errorMessage = err.localizedMessage ?: "No se pudo completar el inicio de sesión."
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun signOut(onSignedOut: () -> Unit = {}) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                authRepository.signOut()
                _uiState.value = NexaAccountUiState(
                    isInitializing = false,
                    isSigningIn = false,
                    currentUser = null,
                    profile = null,
                    errorMessage = null
                )
            }
            onSignedOut()
        }
    }
}

class NexaAuthViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(NexaAuthViewModel::class.java)) {
            return NexaAuthViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
