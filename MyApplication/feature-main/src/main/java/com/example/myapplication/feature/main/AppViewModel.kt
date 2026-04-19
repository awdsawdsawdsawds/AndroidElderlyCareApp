package com.example.myapplication.feature.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.AppTab
import com.example.myapplication.data.model.ChatItem
import com.example.myapplication.data.model.FamilyDashboardData
import com.example.myapplication.data.model.HealthRecord
import com.example.myapplication.data.model.InfoCardData
import com.example.myapplication.data.model.MessageItem
import com.example.myapplication.data.model.ProfileInfo
import com.example.myapplication.data.model.ServiceItem
import com.example.myapplication.data.model.StaffTaskItem
import com.example.myapplication.data.model.TabId
import com.example.myapplication.data.model.UserSession
import com.example.myapplication.data.repository.ElderCareRepository
import kotlinx.coroutines.launch

data class AppUiState(
    val session: UserSession? = null,
    val tabs: List<AppTab> = emptyList(),
    val selectedTab: TabId = TabId.HOME,
    val homeCards: List<InfoCardData> = emptyList(),
    val services: List<ServiceItem> = emptyList(),
    val healthRecords: List<HealthRecord> = emptyList(),
    val messages: List<MessageItem> = emptyList(),
    val familyDashboard: FamilyDashboardData? = null,
    val chatItems: List<ChatItem> = emptyList(),
    val adminCards: List<InfoCardData> = emptyList(),
    val staffTasks: List<StaffTaskItem> = emptyList(),
    val profile: ProfileInfo? = null,
    val selectedService: String = "",
    val booked: Boolean = false,
    val synced: Boolean = false,
    val sosSent: Boolean = false,
    val largeFontEnabled: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class AppViewModel(
    private val repository: ElderCareRepository
) : ViewModel() {
    var uiState by mutableStateOf(AppUiState())
        private set

    fun onLoginSuccess(session: UserSession) {
        val tabs = repository.tabsForRole(session.role)
        uiState = uiState.copy(
            session = session,
            tabs = tabs,
            selectedTab = tabs.firstOrNull()?.id ?: TabId.HOME,
            homeCards = emptyList(),
            services = emptyList(),
            healthRecords = emptyList(),
            messages = emptyList(),
            familyDashboard = null,
            chatItems = emptyList(),
            adminCards = emptyList(),
            staffTasks = emptyList(),
            profile = null,
            selectedService = "",
            booked = false,
            synced = false,
            sosSent = false,
            largeFontEnabled = false,
            errorMessage = null
        )
        refreshAll()
    }

    fun logout() {
        uiState = AppUiState()
    }

    fun switchTab(tab: TabId) {
        uiState = uiState.copy(selectedTab = tab)
    }

    fun selectService(serviceName: String) {
        uiState = uiState.copy(selectedService = serviceName)
    }

    fun submitBooking() {
        val session = uiState.session ?: return
        val service = uiState.services.firstOrNull { it.name == uiState.selectedService } ?: return
        viewModelScope.launch {
            repository.submitBooking(session, service)
                .onSuccess {
                    uiState = uiState.copy(booked = true, errorMessage = null)
                    refreshAll()
                }
                .onFailure { error ->
                    uiState = uiState.copy(errorMessage = error.message ?: "预约失败")
                }
        }
    }

    fun syncHealth() {
        val session = uiState.session ?: return
        viewModelScope.launch {
            repository.syncHealth(session)
                .onSuccess {
                    uiState = uiState.copy(synced = true, errorMessage = null)
                    refreshAll()
                }
                .onFailure { error ->
                    uiState = uiState.copy(errorMessage = error.message ?: "同步失败")
                }
        }
    }

    fun triggerSos() {
        val session = uiState.session ?: return
        viewModelScope.launch {
            repository.triggerSos(session)
                .onSuccess {
                    uiState = uiState.copy(sosSent = true, errorMessage = null)
                    refreshAll()
                }
                .onFailure { error ->
                    uiState = uiState.copy(errorMessage = error.message ?: "求助失败")
                }
        }
    }

    fun setLargeFont(enabled: Boolean) {
        val session = uiState.session ?: return
        uiState = uiState.copy(largeFontEnabled = enabled)
        viewModelScope.launch {
            repository.updateFontScale(session, enabled)
                .onFailure { error ->
                    uiState = uiState.copy(
                        largeFontEnabled = !enabled,
                        errorMessage = error.message ?: "保存字体设置失败"
                    )
                }
        }
    }

    fun updateStaffTaskStatus(bookingId: Int, status: String) {
        val session = uiState.session ?: return
        viewModelScope.launch {
            repository.updateStaffTaskStatus(session, bookingId, status)
                .onSuccess {
                    uiState = uiState.copy(errorMessage = null)
                    refreshAll()
                }
                .onFailure { error ->
                    uiState = uiState.copy(errorMessage = error.message ?: "更新任务状态失败")
                }
        }
    }

    fun sendChat(content: String) {
        val session = uiState.session ?: return
        if (content.isBlank()) return
        viewModelScope.launch {
            repository.sendChat(session, content.trim())
                .onSuccess {
                    uiState = uiState.copy(errorMessage = null)
                    refreshAll()
                }
                .onFailure { error ->
                    uiState = uiState.copy(errorMessage = error.message ?: "发送消息失败")
                }
        }
    }

    private fun refreshAll() {
        val session = uiState.session ?: return
        viewModelScope.launch {
            uiState = uiState.copy(isLoading = true, errorMessage = null)
            runCatching {
                val homeCards = repository.homeCards(session)
                val services = repository.bookingServices(session)
                val healthRecords = repository.healthRecords(session)
                val messages = repository.messages(session)
                val familyDashboard = repository.familyDashboard(session)
                val chatItems = repository.chatItems(session)
                val adminCards = repository.adminCards(session)
                val staffTasks = repository.staffTasks(session)
                val profile = repository.profile(session)
                uiState = uiState.copy(
                    homeCards = homeCards,
                    services = services,
                    healthRecords = healthRecords,
                    messages = messages,
                    familyDashboard = familyDashboard,
                    chatItems = chatItems,
                    adminCards = adminCards,
                    staffTasks = staffTasks,
                    profile = profile,
                    largeFontEnabled = profile.fontScale > 1.05f,
                    selectedService = uiState.selectedService.ifBlank { services.firstOrNull()?.name.orEmpty() },
                    isLoading = false
                )
            }.onFailure { error ->
                uiState = uiState.copy(
                    isLoading = false,
                    errorMessage = error.message ?: "加载失败"
                )
            }
        }
    }

    class Factory(
        private val repository: ElderCareRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppViewModel(repository) as T
        }
    }
}
