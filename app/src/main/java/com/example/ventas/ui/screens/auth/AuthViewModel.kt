package com.example.ventas.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ventas.data.local.entities.UserEntity
import com.example.ventas.data.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthState(
    val isLoading: Boolean = false,
    val currentUser: UserEntity? = null,
    val errorMessage: String? = null,
    val isRegisteredSuccess: Boolean = false
)

class AuthViewModel(private val userRepository: UserRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthState())
    val uiState: StateFlow<AuthState> = _uiState.asStateFlow()

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Por favor ingresa correo y contraseña")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val result = userRepository.loginUser(email.trim(), password.trim())
            result.fold(
                onSuccess = { user ->
                    _uiState.value = AuthState(currentUser = user)
                },
                onFailure = { error ->
                    _uiState.value = AuthState(errorMessage = error.message ?: "Error al iniciar sesión")
                }
            )
        }
    }

    fun register(name: String, email: String, password: String, role: String) {
        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Todos los campos son obligatorios")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val newUser = UserEntity(
                name = name.trim(),
                email = email.trim(),
                passwordHash = password.trim(),
                role = role
            )
            val result = userRepository.registerUser(newUser)
            result.fold(
                onSuccess = { id ->
                    _uiState.value = AuthState(
                        currentUser = newUser.copy(id = id.toInt()),
                        isRegisteredSuccess = true
                    )
                },
                onFailure = { error ->
                    _uiState.value = AuthState(errorMessage = error.message ?: "Error al registrar usuario")
                }
            )
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun logout() {
        _uiState.value = AuthState()
    }
}
