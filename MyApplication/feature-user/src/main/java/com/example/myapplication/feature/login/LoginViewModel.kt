package com.example.myapplication.feature.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.LoginMethod
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.model.UserSession
import com.example.myapplication.data.repository.ElderCareRepository
import kotlinx.coroutines.launch

data class LoginUiState(
    val selectedRole: UserRole = UserRole.ELDER,
    val loginMethod: LoginMethod = LoginMethod.CODE,
    val account: String = "13800138000",
    val credential: String = "123456",
    val isLoading: Boolean = false
)

class LoginViewModel(
    private val repository: ElderCareRepository
) : ViewModel() {
    var uiState by mutableStateOf(LoginUiState())
        private set

    fun onRoleSelected(role: UserRole) {
        val account = defaultAccount(role)
        val credential = defaultCredential(role, uiState.loginMethod)
        uiState = uiState.copy(selectedRole = role, account = account, credential = credential)
    }

    fun onLoginMethodSelected(method: LoginMethod) {
        val credential = defaultCredential(uiState.selectedRole, method)
        uiState = uiState.copy(loginMethod = method, credential = credential)
    }

    fun onAccountChanged(value: String) {
        uiState = uiState.copy(account = value)
    }

    fun onCredentialChanged(value: String) {
        uiState = uiState.copy(credential = value)
    }

    fun login(
        onSuccess: (UserSession) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        if (uiState.isLoading) return
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true)
            repository.login(
                role = uiState.selectedRole,
                method = uiState.loginMethod,
                account = uiState.account,
                credential = uiState.credential
            ).onSuccess(onSuccess).onFailure(onFailure)
            uiState = uiState.copy(isLoading = false)
        }
    }

    private fun defaultAccount(role: UserRole): String =
        when (role) {
            UserRole.ELDER -> "13800138000"
            UserRole.FAMILY -> "13900001111"
            UserRole.STAFF -> "13788886666"
            UserRole.ADMIN -> "admin001"
        }

    private fun defaultCredential(role: UserRole, method: LoginMethod): String =
        when (method) {
            LoginMethod.CODE -> "123456"
            LoginMethod.PASSWORD -> if (role == UserRole.ADMIN) "admin123" else "888888"
            LoginMethod.FACE -> ""
        }

    class Factory(
        private val repository: ElderCareRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LoginViewModel(repository) as T
        }
    }
}
