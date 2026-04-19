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
import org.json.JSONArray
import org.json.JSONObject

class ApiElderCareRepository(
    private val apiClient: ApiClient = ApiClient()
) : ElderCareRepository {

    override suspend fun login(
        role: UserRole,
        method: LoginMethod,
        account: String,
        credential: String
    ): Result<UserSession> = runCatching {
        val data = when (method) {
            LoginMethod.FACE -> apiClient.post(
                "/auth/face-login",
                body = JSONObject()
                    .put("account", account.trim())
                    .put("role", role.apiValue())
            )
            else -> apiClient.post(
                "/auth/login",
                body = JSONObject()
                    .put("account", account.trim())
                    .put("loginMethod", method.apiValue())
                    .put("credential", credential)
                    .put("role", role.apiValue())
            )
        } as JSONObject

        val user = data.getJSONObject("user")
        UserSession(
            userId = user.getInt("userId"),
            role = role,
            displayName = user.getString("name"),
            account = account.trim(),
            token = data.getString("accessToken")
        )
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
        UserRole.ELDER -> loadElderHomeCards(session)
        UserRole.FAMILY -> loadFamilyHomeCards(session)
        UserRole.STAFF -> loadStaffHomeCards(session)
        UserRole.ADMIN -> loadAdminHomeCards(session)
    }

    override suspend fun bookingServices(session: UserSession): List<ServiceItem> {
        val data = apiClient.get("/services", token = session.token) as JSONArray
        return List(data.length()) { index ->
            val item = data.getJSONObject(index)
            ServiceItem(
                id = item.getInt("id"),
                name = item.getString("name"),
                price = "${item.getDouble("price").cleanPrice()} 元/次",
                desc = item.getString("desc"),
                status = item.optString("status", "active")
            )
        }
    }

    override suspend fun healthRecords(session: UserSession): List<HealthRecord> {
        val data = apiClient.get("/health/records", token = session.token) as JSONArray
        return List(data.length()) { index ->
            val item = data.getJSONObject(index)
            HealthRecord(
                date = item.getString("date"),
                text = buildHealthText(item),
                level = item.optString("level", "正常")
            )
        }
    }

    override suspend fun messages(session: UserSession): List<MessageItem> {
        val data = apiClient.get("/messages", token = session.token) as JSONArray
        return List(data.length()) { index ->
            val item = data.getJSONObject(index)
            MessageItem(
                title = item.getString("title"),
                summary = item.getString("content"),
                time = item.getString("createdAt").takeLast(8)
            )
        }
    }

    override suspend fun familyDashboard(session: UserSession): FamilyDashboardData? {
        if (session.role != UserRole.FAMILY) return null
        val data = apiClient.get("/family/dashboard", token = session.token) as JSONObject
        val elder = data.optJSONObject("elder") ?: return null
        val bookings = data.optJSONArray("bookings") ?: JSONArray()
        val health = data.optJSONArray("health") ?: JSONArray()
        val sos = data.optJSONArray("sos") ?: JSONArray()
        return FamilyDashboardData(
            elderName = elder.optString("name", "已绑定老人"),
            bookings = List(bookings.length()) { index ->
                val item = bookings.getJSONObject(index)
                FamilyBookingItem(
                    bookingId = item.getInt("bookingId"),
                    serviceName = item.getString("serviceName"),
                    scheduleTime = item.getString("scheduleTime"),
                    status = item.getString("status")
                )
            },
            health = List(health.length()) { index ->
                val item = health.getJSONObject(index)
                FamilyHealthItem(
                    date = item.getString("date"),
                    level = item.getString("level"),
                    alertFlag = item.optBoolean("alertFlag", false)
                )
            },
            sos = List(sos.length()) { index ->
                val item = sos.getJSONObject(index)
                FamilySosItem(
                    sosId = item.getInt("sosId"),
                    locationText = item.getString("locationText"),
                    status = item.getString("status"),
                    createdAt = item.getString("createdAt")
                )
            }
        )
    }

    override suspend fun chatItems(session: UserSession): List<ChatItem> {
        if (session.role !in setOf(UserRole.FAMILY, UserRole.STAFF)) return emptyList()
        val data = apiClient.get("/chats", token = session.token) as JSONArray
        return List(data.length()) { index ->
            val item = data.getJSONObject(index)
            ChatItem(
                senderRole = item.getString("senderRole"),
                content = item.getString("content"),
                time = item.getString("createdAt").takeLast(8)
            )
        }
    }

    override suspend fun adminCards(session: UserSession): List<InfoCardData> {
        if (session.role != UserRole.ADMIN) return emptyList()
        return loadAdminSummaryCards(session)
    }

    override suspend fun pendingStaffs(session: UserSession): List<AdminPendingStaffItem> {
        if (session.role != UserRole.ADMIN) return emptyList()
        val data = apiClient.get("/admin/pending-staffs", token = session.token) as JSONArray
        return List(data.length()) { index ->
            val item = data.getJSONObject(index)
            AdminPendingStaffItem(
                staffId = item.getInt("staffId"),
                name = item.getString("name"),
                tags = item.optString("tags", ""),
                score = item.optDouble("score", 0.0)
            )
        }
    }

    override suspend fun staffTasks(session: UserSession): List<StaffTaskItem> {
        if (session.role != UserRole.STAFF) return emptyList()
        val data = apiClient.get("/staff/tasks", token = session.token) as JSONArray
        return List(data.length()) { index ->
            val item = data.getJSONObject(index)
            StaffTaskItem(
                bookingId = item.getInt("bookingId"),
                serviceName = item.getString("serviceName"),
                scheduleTime = item.getString("scheduleTime"),
                address = item.getString("address"),
                status = item.getString("status"),
                elderName = item.optString("elderName", "老人用户")
            )
        }
    }

    override suspend fun profile(session: UserSession): ProfileInfo {
        val data = apiClient.get("/user/profile", token = session.token) as JSONObject
        val contactName = data.optString("emergencyContactName", "未设置")
        val contactPhone = data.optString("emergencyContactPhone", "未设置")
        return ProfileInfo(
            name = data.optString("name", session.displayName),
            account = session.account,
            roleLabel = session.role.label,
            emergencyContact = "$contactName $contactPhone".trim(),
            fontScale = data.optDouble("fontScale", 1.0).toFloat()
        )
    }

    override suspend fun submitBooking(session: UserSession, service: ServiceItem): Result<Unit> = runCatching {
        apiClient.post(
            "/bookings",
            token = session.token,
            body = JSONObject()
                .put("serviceId", service.id)
                .put("scheduleTime", "2026-04-19 09:30")
                .put("address", "幸福社区 3 栋 2 单元")
                .put("remark", "前端演示提交预约")
        )
        Unit
    }

    override suspend fun syncHealth(session: UserSession): Result<Unit> = runCatching {
        apiClient.post("/health/sync-mock", token = session.token)
        Unit
    }

    override suspend fun triggerSos(session: UserSession): Result<Unit> = runCatching {
        apiClient.post(
            "/emergency/sos",
            token = session.token,
            body = JSONObject()
                .put("locationText", "幸福社区 3 栋 2 单元")
                .put("healthSummary", "前端演示触发紧急求助")
                .put("contactTargets", JSONArray().put("family").put("community"))
        )
        Unit
    }

    override suspend fun updateFontScale(session: UserSession, largeFontEnabled: Boolean): Result<Float> = runCatching {
        val fontScale = if (largeFontEnabled) 1.15 else 1.0
        val data = apiClient.post(
            "/user/font-scale",
            token = session.token,
            body = JSONObject().put("fontScale", fontScale)
        ) as JSONObject
        data.optDouble("fontScale", fontScale).toFloat()
    }

    override suspend fun updateStaffTaskStatus(session: UserSession, bookingId: Int, status: String): Result<Unit> = runCatching {
        val actionPath = when (status) {
            "accepted" -> "accept"
            "in_service" -> "start"
            "completed" -> "complete"
            else -> error("不支持的任务状态")
        }
        apiClient.post("/bookings/$bookingId/$actionPath", token = session.token)
        Unit
    }

    override suspend fun sendChat(session: UserSession, content: String): Result<Unit> = runCatching {
        apiClient.post(
            "/chats/send",
            token = session.token,
            body = JSONObject()
                .put("staffAccount", "13788886666")
                .put("content", content)
        )
        Unit
    }

    override suspend fun approveStaff(session: UserSession, staffId: Int): Result<Unit> = runCatching {
        apiClient.post("/admin/staff/$staffId/approve", token = session.token)
        Unit
    }

    override suspend fun toggleServiceStatus(session: UserSession, service: ServiceItem): Result<Unit> = runCatching {
        val nextStatus = if (service.status == "active") "inactive" else "active"
        apiClient.put(
            "/admin/services/${service.id}",
            token = session.token,
            body = JSONObject().put("status", nextStatus)
        )
        Unit
    }

    private suspend fun loadElderHomeCards(session: UserSession): List<InfoCardData> {
        val data = apiClient.get("/dashboard/home", token = session.token) as JSONObject
        val cards = mutableListOf<InfoCardData>()
        cards += InfoCardData("问候语", data.optString("greeting", "欢迎回来"))

        val todayHealth = data.optJSONObject("todayHealth")
        if (todayHealth != null) {
            val healthContent = buildString {
                append(todayHealth.optString("date", "今日"))
                val bp = todayHealth.optString("bloodPressure", "")
                val hr = todayHealth.optString("heartRate", "")
                val level = todayHealth.optString("level", "")
                if (bp.isNotBlank()) append("\n血压 $bp")
                if (hr.isNotBlank()) append("，心率 $hr")
                if (level.isNotBlank()) append("\n状态：$level")
            }
            cards += InfoCardData("今日健康", healthContent.trim())
        }

        val booking = data.optJSONObject("pendingBooking")
        if (booking != null) {
            cards += InfoCardData(
                "待服务",
                "${booking.optString("serviceName", "服务待确认")} | ${booking.optString("scheduleTime", "")} | ${booking.optString("status", "")}"
            )
        }

        val message = data.optJSONObject("latestMessage")
        if (message != null) {
            cards += InfoCardData(
                "最新消息",
                "${message.optString("title", "")}\n${message.optString("content", "")}".trim()
            )
        }

        val quickServices = data.optJSONArray("quickServices")
        if (quickServices != null && quickServices.length() > 0) {
            val names = List(minOf(3, quickServices.length())) { index ->
                quickServices.getJSONObject(index).optString("name")
            }.joinToString("、")
            cards += InfoCardData("快捷服务", names)
        }
        return cards
    }

    private suspend fun loadFamilyHomeCards(session: UserSession): List<InfoCardData> {
        val data = apiClient.get("/family/dashboard", token = session.token) as JSONObject
        val cards = mutableListOf<InfoCardData>()

        val health = data.optJSONArray("health")
        if (health != null && health.length() > 0) {
            val latest = health.getJSONObject(0)
            cards += InfoCardData(
                "老人状态",
                "${latest.optString("date", "")} ${latest.optString("level", "状态稳定")}"
            )
            cards += InfoCardData(
                "异常提醒",
                if (latest.optBoolean("alertFlag")) "检测到健康预警，请及时关注。" else "当前未发现新的健康预警。"
            )
        }

        val bookings = data.optJSONArray("bookings")
        if (bookings != null && bookings.length() > 0) {
            val latest = bookings.getJSONObject(0)
            cards += InfoCardData(
                "预约进度",
                "${latest.optString("serviceName", "")}：${latest.optString("status", "")}"
            )
        }

        val sos = data.optJSONArray("sos")
        if (sos != null && sos.length() > 0) {
            val latest = sos.getJSONObject(0)
            cards += InfoCardData(
                "最近求助",
                "${latest.optString("createdAt", "").take(16)} ${latest.optString("status", "")}"
            )
        }

        if (cards.isEmpty()) {
            cards += InfoCardData("家属联动", "当前暂无老人的预约、健康或求助数据。")
        }
        return cards
    }

    private suspend fun loadStaffHomeCards(session: UserSession): List<InfoCardData> {
        val data = apiClient.get("/staff/dashboard", token = session.token) as JSONObject
        return listOf(
            InfoCardData("待处理任务", "当前共有 ${data.optInt("totalTaskCount", 0)} 个任务，其中待接单 ${data.optInt("pendingTaskCount", 0)} 个"),
            InfoCardData("沟通提醒", data.optString("latestChat", "当前暂无新的家属沟通消息")),
            InfoCardData("消息中心", "服务人员消息 ${data.optInt("messageCount", 0)} 条")
        )
    }

    private suspend fun loadAdminHomeCards(session: UserSession): List<InfoCardData> {
        val cards = loadAdminSummaryCards(session)
        return if (cards.isEmpty()) {
            listOf(InfoCardData("管理中心", "当前暂无可展示的后台统计数据。"))
        } else {
            cards
        }
    }

    private suspend fun loadAdminSummaryCards(session: UserSession): List<InfoCardData> {
        val dashboard = apiClient.get("/admin/dashboard", token = session.token) as JSONObject
        return listOf(
            InfoCardData("服务人员审核", "待审核 ${dashboard.optInt("pendingStaffCount", 0)} 人"),
            InfoCardData("服务项目管理", "当前已上架服务 ${dashboard.optInt("serviceCount", 0)} 项"),
            InfoCardData("平台消息", "管理员消息 ${dashboard.optInt("adminMessageCount", 0)} 条")
        )
    }

    private fun buildHealthText(item: JSONObject): String {
        val parts = mutableListOf<String>()
        val high = item.optInt("bloodPressureHigh", -1)
        val low = item.optInt("bloodPressureLow", -1)
        if (high > 0 && low > 0) {
            parts += "血压 $high/$low"
        }
        val heartRate = item.optInt("heartRate", -1)
        if (heartRate > 0) {
            parts += "心率 $heartRate"
        }
        val sugar = item.optDouble("bloodSugar", Double.NaN)
        if (!sugar.isNaN()) {
            parts += "血糖 ${sugar.cleanPrice()} mmol/L"
        }
        return if (parts.isEmpty()) "暂无详细指标" else parts.joinToString("，")
    }

    private fun UserRole.apiValue(): String = when (this) {
        UserRole.ELDER -> "elder"
        UserRole.FAMILY -> "family"
        UserRole.STAFF -> "staff"
        UserRole.ADMIN -> "admin"
    }

    private fun LoginMethod.apiValue(): String = when (this) {
        LoginMethod.CODE -> "code"
        LoginMethod.PASSWORD -> "password"
        LoginMethod.FACE -> "face"
    }

    private fun Double.cleanPrice(): String =
        if (this % 1.0 == 0.0) toInt().toString() else String.format("%.1f", this)
}
