package com.example.myapplication.data.repository

import com.example.myapplication.data.model.AppTab
import com.example.myapplication.data.model.AdminPendingStaffItem
import com.example.myapplication.data.model.ChatItem
import com.example.myapplication.data.model.FamilyDashboardData
import com.example.myapplication.data.model.HealthRecord
import com.example.myapplication.data.model.InfoCardData
import com.example.myapplication.data.model.LoginMethod
import com.example.myapplication.data.model.MessageItem
import com.example.myapplication.data.model.ProfileInfo
import com.example.myapplication.data.model.ServiceItem
import com.example.myapplication.data.model.StaffTaskItem
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.model.UserSession

interface ElderCareRepository {
    suspend fun login(
        role: UserRole,
        method: LoginMethod,
        account: String,
        credential: String
    ): Result<UserSession>

    fun tabsForRole(role: UserRole): List<AppTab>
    suspend fun homeCards(session: UserSession): List<InfoCardData>
    suspend fun bookingServices(session: UserSession): List<ServiceItem>
    suspend fun healthRecords(session: UserSession): List<HealthRecord>
    suspend fun messages(session: UserSession): List<MessageItem>
    suspend fun familyDashboard(session: UserSession): FamilyDashboardData?
    suspend fun chatItems(session: UserSession): List<ChatItem>
    suspend fun adminCards(session: UserSession): List<InfoCardData>
    suspend fun pendingStaffs(session: UserSession): List<AdminPendingStaffItem>
    suspend fun staffTasks(session: UserSession): List<StaffTaskItem>
    suspend fun profile(session: UserSession): ProfileInfo
    suspend fun submitBooking(session: UserSession, service: ServiceItem): Result<Unit>
    suspend fun syncHealth(session: UserSession): Result<Unit>
    suspend fun triggerSos(session: UserSession): Result<Unit>
    suspend fun updateFontScale(session: UserSession, largeFontEnabled: Boolean): Result<Float>
    suspend fun updateStaffTaskStatus(session: UserSession, bookingId: Int, status: String): Result<Unit>
    suspend fun sendChat(session: UserSession, content: String): Result<Unit>
    suspend fun approveStaff(session: UserSession, staffId: Int): Result<Unit>
    suspend fun toggleServiceStatus(session: UserSession, service: ServiceItem): Result<Unit>
}
