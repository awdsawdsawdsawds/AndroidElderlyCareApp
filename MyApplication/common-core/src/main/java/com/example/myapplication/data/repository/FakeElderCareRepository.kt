package com.example.myapplication.data.repository

import com.example.myapplication.data.model.AppTab
import com.example.myapplication.data.model.AdminPendingStaffItem
import com.example.myapplication.data.model.ChatItem
import com.example.myapplication.data.model.FamilyBookingItem
import com.example.myapplication.data.model.FamilyDashboardData
import com.example.myapplication.data.model.FamilyHealthItem
import com.example.myapplication.data.model.FamilySosItem
import com.example.myapplication.data.model.HealthRecord
import com.example.myapplication.data.model.InfoCardData
import com.example.myapplication.data.model.LoginMethod
import com.example.myapplication.data.model.MessageItem
import com.example.myapplication.data.model.ProfileInfo
import com.example.myapplication.data.model.ServiceItem
import com.example.myapplication.data.model.StaffTaskItem
import com.example.myapplication.data.model.TabId
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.model.UserSession

class FakeElderCareRepository : ElderCareRepository {
    private val elderAccount = "13800138000"
    private val familyAccount = "13900001111"
    private val staffAccount = "13788886666"
    private val adminAccount = "admin001"
    private val code = "123456"
    private val adminPassword = "admin123"
    private val defaultPassword = "888888"

    override suspend fun login(
        role: UserRole,
        method: LoginMethod,
        account: String,
        credential: String
    ): Result<UserSession> {
        val matchedRole = roleByAccount(account.trim())
            ?: return Result.failure(IllegalArgumentException("账号不存在，请使用演示账号"))

        if (matchedRole != role) {
            return Result.failure(IllegalArgumentException("账号与角色不匹配"))
        }

        if (method != LoginMethod.FACE) {
            val expected = expectedCredential(role, method)
            if (credential != expected) {
                return Result.failure(IllegalArgumentException("凭证错误，请检查验证码或密码"))
            }
        }

        val displayName = when (role) {
            UserRole.ELDER -> "张奶奶"
            UserRole.FAMILY -> "李华（家属）"
            UserRole.STAFF -> "王护理"
            UserRole.ADMIN -> "管理员"
        }
        return Result.success(UserSession(userId = 1, role = role, displayName = displayName, account = account.trim(), token = "fake-token"))
    }

    override fun tabsForRole(role: UserRole): List<AppTab> = when (role) {
        UserRole.ELDER -> listOf(
            AppTab(TabId.HOME, "首页"),
            AppTab(TabId.BOOKING, "预约"),
            AppTab(TabId.HEALTH, "健康"),
            AppTab(TabId.EMERGENCY, "求助"),
            AppTab(TabId.MESSAGE, "消息"),
            AppTab(TabId.PROFILE, "我的")
        )
        UserRole.FAMILY -> listOf(
            AppTab(TabId.HOME, "首页"),
            AppTab(TabId.BOOKING, "联动"),
            AppTab(TabId.CHAT, "沟通"),
            AppTab(TabId.MESSAGE, "消息"),
            AppTab(TabId.PROFILE, "我的")
        )
        UserRole.STAFF -> listOf(
            AppTab(TabId.HOME, "首页"),
            AppTab(TabId.BOOKING, "任务"),
            AppTab(TabId.MESSAGE, "消息"),
            AppTab(TabId.PROFILE, "我的")
        )
        UserRole.ADMIN -> listOf(
            AppTab(TabId.HOME, "首页"),
            AppTab(TabId.ADMIN, "管理"),
            AppTab(TabId.MESSAGE, "消息"),
            AppTab(TabId.PROFILE, "我的")
        )
    }

    override suspend fun homeCards(session: UserSession): List<InfoCardData> = when (session.role) {
        UserRole.ELDER -> listOf(
            InfoCardData("问候语", "张奶奶，上午好，今天也要按时测量血压哦。"),
            InfoCardData("今日健康", "血压 128/82 mmHg，心率 76 次/分，睡眠 7.5 小时"),
            InfoCardData("待服务", "上门助洁 | 2025-05-21 09:30 | 待上门"),
            InfoCardData("一键求助", "首页已放置醒目 SOS 按钮，可快速触发")
        )
        UserRole.FAMILY -> listOf(
            InfoCardData("老人状态", "今日状态稳定"),
            InfoCardData("异常提醒", "近 3 日血压略高，请关注复测"),
            InfoCardData("预约进度", "上门助洁：已接单，预计 30 分钟后到达"),
            InfoCardData("最近求助", "2025-05-20 21:13 已响应")
        )
        UserRole.STAFF -> listOf(
            InfoCardData("待接单", "上门护理 #BK20250521001 | 14:00 | 待出发"),
            InfoCardData("服务变更", "2 条任务时间有调整，请及时确认"),
            InfoCardData("评价概览", "综合评分 4.9，服务次数 286")
        )
        UserRole.ADMIN -> listOf(
            InfoCardData("审核待办", "待审核服务人员 3 人"),
            InfoCardData("异常订单", "异常订单 2 条"),
            InfoCardData("公告待发布", "待发布公告 1 条")
        )
    }

    override suspend fun bookingServices(session: UserSession): List<ServiceItem> = listOf(
        ServiceItem(1, "助餐配送", "18 元/次", "午餐配送到家，适合行动不便老人", "active"),
        ServiceItem(2, "上门助洁", "88 元/次", "两小时居家清洁服务", "active"),
        ServiceItem(3, "康复陪护", "120 元/次", "陪同散步、康复训练与基础照护", "inactive")
    )

    override suspend fun healthRecords(session: UserSession): List<HealthRecord> = listOf(
        HealthRecord("2025-05-18", "血压 132/85，心率 79", "正常偏高"),
        HealthRecord("2025-05-19", "血糖 6.2 mmol/L", "正常"),
        HealthRecord("2025-05-20", "血压 128/82，心率 76", "稳定")
    )

    override suspend fun messages(session: UserSession): List<MessageItem> = listOf(
        MessageItem("预约成功通知", "您预约的上门助洁服务已提交成功", "10:20"),
        MessageItem("健康提醒", "今日尚未录入血压，请及时测量", "08:00"),
        MessageItem("紧急求助提醒", "张奶奶已触发一键求助，请尽快查看", "21:13")
    )

    override suspend fun familyDashboard(session: UserSession): FamilyDashboardData? = FamilyDashboardData(
        elderName = "张奶奶",
        bookings = listOf(
            FamilyBookingItem(1001, "上门助洁", "2025-05-21 09:30", "待上门")
        ),
        health = listOf(
            FamilyHealthItem("2025-05-20", "稳定", false),
            FamilyHealthItem("2025-05-19", "正常偏高", true)
        ),
        sos = listOf(
            FamilySosItem(3001, "幸福社区 3 栋 2 单元", "家属已响应", "2025-05-20 21:13")
        )
    )

    override suspend fun chatItems(session: UserSession): List<ChatItem> = listOf(
        ChatItem("family", "麻烦提前 10 分钟电话联系我。", "10:20"),
        ChatItem("staff", "收到，我会提前联系。", "10:22")
    )

    override suspend fun adminCards(session: UserSession): List<InfoCardData> = listOf(
        InfoCardData("服务人员审核", "待审核：3 人"),
        InfoCardData("服务项目管理", "可新增/修改服务项目（当前为演示页）"),
        InfoCardData("异常订单处理", "异常订单：2 条"),
        InfoCardData("公告管理", "待发布公告：1 条")
    )

    override suspend fun pendingStaffs(session: UserSession): List<AdminPendingStaffItem> = listOf(
        AdminPendingStaffItem(2, "赵护理", "助洁,陪护", 4.7)
    )

    override suspend fun staffTasks(session: UserSession): List<StaffTaskItem> = listOf(
        StaffTaskItem(
            bookingId = 1001,
            serviceName = "上门助洁",
            scheduleTime = "2025-05-21 09:30",
            address = "幸福社区 3 栋 2 单元",
            status = "待出发",
            elderName = "张奶奶"
        ),
        StaffTaskItem(
            bookingId = 1002,
            serviceName = "康复陪护",
            scheduleTime = "2025-05-21 14:00",
            address = "幸福社区 5 栋 1 单元",
            status = "已接单",
            elderName = "张奶奶"
        )
    )

    override suspend fun profile(session: UserSession): ProfileInfo = ProfileInfo(
        name = session.displayName,
        account = session.account,
        roleLabel = session.role.label,
        emergencyContact = "李华（儿子） 13900001111",
        fontScale = 1.0f
    )

    override suspend fun submitBooking(session: UserSession, service: ServiceItem): Result<Unit> = Result.success(Unit)

    override suspend fun syncHealth(session: UserSession): Result<Unit> = Result.success(Unit)

    override suspend fun triggerSos(session: UserSession): Result<Unit> = Result.success(Unit)

    override suspend fun updateFontScale(session: UserSession, largeFontEnabled: Boolean): Result<Float> =
        Result.success(if (largeFontEnabled) 1.15f else 1.0f)

    override suspend fun updateStaffTaskStatus(session: UserSession, bookingId: Int, status: String): Result<Unit> =
        Result.success(Unit)

    override suspend fun sendChat(session: UserSession, content: String): Result<Unit> = Result.success(Unit)

    override suspend fun approveStaff(session: UserSession, staffId: Int): Result<Unit> = Result.success(Unit)

    override suspend fun toggleServiceStatus(session: UserSession, service: ServiceItem): Result<Unit> = Result.success(Unit)

    fun defaultAccountForRole(role: UserRole): String = when (role) {
        UserRole.ELDER -> elderAccount
        UserRole.FAMILY -> familyAccount
        UserRole.STAFF -> staffAccount
        UserRole.ADMIN -> adminAccount
    }

    fun expectedCredential(role: UserRole, method: LoginMethod): String = when (method) {
        LoginMethod.CODE -> code
        LoginMethod.PASSWORD -> if (role == UserRole.ADMIN) adminPassword else defaultPassword
        LoginMethod.FACE -> ""
    }

    fun roleByAccount(account: String): UserRole? = when (account) {
        elderAccount -> UserRole.ELDER
        familyAccount -> UserRole.FAMILY
        staffAccount -> UserRole.STAFF
        adminAccount -> UserRole.ADMIN
        else -> null
    }
}
