package com.example.myapplication.data.model

enum class UserRole(val label: String) {
    ELDER("老人"),
    FAMILY("家属"),
    STAFF("服务人员"),
    ADMIN("管理员")
}

enum class LoginMethod(val label: String) {
    CODE("验证码登录"),
    PASSWORD("密码登录"),
    FACE("人脸演示登录")
}

enum class TabId {
    HOME, BOOKING, HEALTH, EMERGENCY, CHAT, MESSAGE, PROFILE, ADMIN
}

data class UserSession(
    val userId: Int,
    val role: UserRole,
    val displayName: String,
    val account: String,
    val token: String
)

data class AppTab(
    val id: TabId,
    val label: String
)

data class InfoCardData(
    val title: String,
    val content: String
)

data class ServiceItem(
    val id: Int,
    val name: String,
    val price: String,
    val desc: String,
    val status: String = "active"
)

data class HealthRecord(
    val date: String,
    val text: String,
    val level: String
)

data class MessageItem(
    val title: String,
    val summary: String,
    val time: String
)

data class ChatItem(
    val senderRole: String,
    val content: String,
    val time: String
)

data class FamilyBookingItem(
    val bookingId: Int,
    val serviceName: String,
    val scheduleTime: String,
    val status: String
)

data class FamilyHealthItem(
    val date: String,
    val level: String,
    val alertFlag: Boolean
)

data class FamilySosItem(
    val sosId: Int,
    val locationText: String,
    val status: String,
    val createdAt: String
)

data class FamilyDashboardData(
    val elderName: String,
    val bookings: List<FamilyBookingItem>,
    val health: List<FamilyHealthItem>,
    val sos: List<FamilySosItem>
)

data class AdminPendingStaffItem(
    val staffId: Int,
    val name: String,
    val tags: String,
    val score: Double
)

data class StaffTaskItem(
    val bookingId: Int,
    val serviceName: String,
    val scheduleTime: String,
    val address: String,
    val status: String,
    val elderName: String
)

data class ProfileInfo(
    val name: String,
    val account: String,
    val roleLabel: String,
    val emergencyContact: String,
    val fontScale: Float = 1.0f
)
