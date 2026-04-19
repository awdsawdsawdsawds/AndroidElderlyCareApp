package com.example.myapplication.feature.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.model.ChatItem
import com.example.myapplication.data.model.FamilyDashboardData
import com.example.myapplication.data.model.HealthRecord
import com.example.myapplication.data.model.InfoCardData
import com.example.myapplication.data.model.MessageItem
import com.example.myapplication.data.model.ServiceItem
import com.example.myapplication.data.model.StaffTaskItem
import com.example.myapplication.data.model.TabId
import com.example.myapplication.data.model.UserRole
import com.example.myapplication.data.model.UserSession

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    appViewModel: AppViewModel
) {
    val uiState = appViewModel.uiState
    val session = uiState.session ?: return

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = session.role.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = session.displayName,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                actions = {
                    TextButton(onClick = appViewModel::logout) {
                        Text("退出登录")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                uiState.tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = uiState.selectedTab == tab.id,
                        onClick = { appViewModel.switchTab(tab.id) },
                        icon = {
                            Icon(
                                imageVector = tabIcon(tab.id),
                                contentDescription = tab.label
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        when (uiState.selectedTab) {
            TabId.HOME -> HomeScreen(session, uiState.homeCards, innerPadding)
            TabId.BOOKING -> when (session.role) {
                UserRole.FAMILY -> FamilyLinkageScreen(
                    dashboard = uiState.familyDashboard,
                    services = uiState.services,
                    selectedService = uiState.selectedService,
                    booked = uiState.booked,
                    onSelectService = appViewModel::selectService,
                    onSubmitBooking = appViewModel::submitBooking,
                    paddingValues = innerPadding
                )
                UserRole.STAFF -> StaffTaskScreen(
                    tasks = uiState.staffTasks,
                    onTaskAction = appViewModel::updateStaffTaskStatus,
                    paddingValues = innerPadding
                )
                else -> BookingScreen(
                    services = uiState.services,
                    selectedService = uiState.selectedService,
                    booked = uiState.booked,
                    onSelectService = appViewModel::selectService,
                    onSubmitBooking = appViewModel::submitBooking,
                    paddingValues = innerPadding
                )
            }
            TabId.HEALTH -> HealthScreen(
                records = uiState.healthRecords,
                synced = uiState.synced,
                onSync = appViewModel::syncHealth,
                paddingValues = innerPadding
            )
            TabId.EMERGENCY -> EmergencyScreen(
                sosSent = uiState.sosSent,
                onTriggerSos = appViewModel::triggerSos,
                paddingValues = innerPadding
            )
            TabId.CHAT -> ChatScreen(
                role = session.role,
                chatItems = uiState.chatItems,
                onSend = appViewModel::sendChat,
                paddingValues = innerPadding
            )
            TabId.MESSAGE -> MessageScreen(uiState.messages, innerPadding)
            TabId.PROFILE -> ProfileScreen(
                sessionName = uiState.profile?.name ?: session.displayName,
                account = uiState.profile?.account ?: session.account,
                roleLabel = uiState.profile?.roleLabel ?: session.role.label,
                emergencyContact = uiState.profile?.emergencyContact ?: "李华（儿子） 13900001111",
                largeFontEnabled = uiState.largeFontEnabled,
                onLargeFontChanged = appViewModel::setLargeFont,
                paddingValues = innerPadding
            )
            TabId.ADMIN -> AdminScreen(uiState.adminCards, innerPadding)
        }
    }
}

@Composable
private fun HomeScreen(session: UserSession, cards: List<InfoCardData>, paddingValues: PaddingValues) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroCard(
                eyebrow = session.role.label,
                title = roleHomeTitle(session),
                description = roleHomeDescription(session.role)
            )
        }
        item { SectionTitle("今日概览", "把最常看的信息放在最上面") }
        if (cards.isEmpty()) {
            item {
                InfoCard("暂无数据", "后端暂未返回首页摘要，稍后可在数据库补充演示数据。", MaterialTheme.colorScheme.primary)
            }
        }
        items(cards) { card ->
            InfoCard(card.title, card.content, accentColorForTitle(card.title))
        }
    }
}

@Composable
private fun FamilyLinkageScreen(
    dashboard: FamilyDashboardData?,
    services: List<ServiceItem>,
    selectedService: String,
    booked: Boolean,
    onSelectService: (String) -> Unit,
    onSubmitBooking: () -> Unit,
    paddingValues: PaddingValues
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroCard(
                eyebrow = "家属联动",
                title = dashboard?.elderName?.let { "正在关注 $it 的居家状态" } ?: "先绑定老人账号",
                description = "这里集中查看老人预约、健康、求助，并支持代老人预约服务。"
            )
        }
        item { SectionTitle("联动概览", "把老人最重要的状态和记录集中展示") }
        item {
            InfoCard(
                "老人状态",
                dashboard?.health?.firstOrNull()?.let {
                    "${it.date} ${it.level}${if (it.alertFlag) "，存在异常提醒" else ""}"
                } ?: "当前暂无健康记录",
                MaterialTheme.colorScheme.secondary
            )
        }
        item {
            InfoCard(
                "预约进度",
                dashboard?.bookings?.firstOrNull()?.let {
                    "${it.serviceName} | ${it.scheduleTime} | ${it.status}"
                } ?: "当前暂无预约记录",
                MaterialTheme.colorScheme.primary
            )
        }
        item {
            InfoCard(
                "最近求助",
                dashboard?.sos?.firstOrNull()?.let {
                    "${it.createdAt.take(16)} | ${it.locationText} | ${it.status}"
                } ?: "当前暂无求助记录",
                MaterialTheme.colorScheme.error
            )
        }
        item { SectionTitle("代老人预约", "家属可以直接替绑定老人提交预约服务") }
        items(services) { service ->
            val selected = selectedService == service.name
            Card(
                onClick = { onSelectService(service.name) },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(service.name, style = MaterialTheme.typography.titleMedium)
                        PillLabel(
                            text = if (selected) "待提交" else service.price,
                            containerColor = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = service.desc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Button(
                onClick = onSubmitBooking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                enabled = selectedService.isNotBlank(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text(if (selectedService.isBlank()) "请选择服务" else "为老人预约 $selectedService")
            }
        }
        if (booked) {
            item {
                InfoCard(
                    "代预约成功",
                    "已将 $selectedService 提交给绑定老人，后续进度会同步展示在家属联动页。",
                    MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun StaffTaskScreen(
    tasks: List<StaffTaskItem>,
    onTaskAction: (Int, String) -> Unit,
    paddingValues: PaddingValues
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SectionTitle("服务任务", "展示服务人员当前可处理的真实任务列表") }
        if (tasks.isEmpty()) {
            item {
                InfoCard("暂无任务", "当前后端没有可分配给服务人员的任务。", MaterialTheme.colorScheme.primary)
            }
        }
        items(tasks) { task ->
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(task.serviceName, style = MaterialTheme.typography.titleMedium)
                        PillLabel(
                            text = task.status,
                            containerColor = accentColorForTitle(task.status).copy(alpha = 0.12f),
                            contentColor = accentColorForTitle(task.status)
                        )
                    }
                    Text(
                        text = "服务对象：${task.elderName}\n时间：${task.scheduleTime}\n地址：${task.address}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (task.status) {
                            "created" -> {
                                Button(
                                    onClick = { onTaskAction(task.bookingId, "accepted") },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("接单")
                                }
                            }
                            "accepted" -> {
                                Button(
                                    onClick = { onTaskAction(task.bookingId, "in_service") },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("开始服务")
                                }
                            }
                            "in_service" -> {
                                Button(
                                    onClick = { onTaskAction(task.bookingId, "completed") },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("完成服务")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatScreen(
    role: UserRole,
    chatItems: List<ChatItem>,
    onSend: (String) -> Unit,
    paddingValues: PaddingValues
) {
    var draft by remember { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroCard(
                eyebrow = if (role == UserRole.FAMILY) "在线沟通" else "沟通记录",
                title = if (role == UserRole.FAMILY) "和服务人员确认服务细节" else "查看家属沟通消息",
                description = if (role == UserRole.FAMILY) "适合确认上门时间、注意事项和异常情况。" else "服务执行前后的沟通内容会集中保留在这里。"
            )
        }
        if (role == UserRole.FAMILY) {
            item {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("输入沟通内容") },
                    placeholder = { Text("例如：麻烦提前 10 分钟电话联系我") }
                )
            }
            item {
                Button(
                    onClick = {
                        onSend(draft)
                        draft = ""
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text("发送给服务人员")
                }
            }
        }
        item { SectionTitle("沟通记录", "展示家属与服务人员之间的最新消息") }
        if (chatItems.isEmpty()) {
            item {
                InfoCard("暂无沟通", "当前还没有沟通消息。", MaterialTheme.colorScheme.primary)
            }
        }
        items(chatItems) { chat ->
            InfoCard(
                title = if (chat.senderRole == "family") "家属消息" else "服务人员消息",
                content = "${chat.time}\n${chat.content}",
                accentColor = if (chat.senderRole == "family") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun BookingScreen(
    services: List<ServiceItem>,
    selectedService: String,
    booked: Boolean,
    onSelectService: (String) -> Unit,
    onSubmitBooking: () -> Unit,
    paddingValues: PaddingValues
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SectionTitle("服务预约", "优先展示服务重点、价格和说明") }
        items(services) { service ->
            val selected = selectedService == service.name
            Card(
                onClick = { onSelectService(service.name) },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 4.dp else 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = service.name,
                            style = MaterialTheme.typography.titleMedium
                        )
                        PillLabel(
                            text = if (selected) "已选中" else service.price,
                            containerColor = if (selected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Text(
                        text = service.desc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!selected) {
                        Text(
                            text = service.price,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        item {
            Button(
                onClick = onSubmitBooking,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                enabled = selectedService.isNotBlank()
            ) {
                Text(if (selectedService.isBlank()) "暂无可预约服务" else "预约 $selectedService")
            }
        }
        if (booked) {
            item {
                InfoCard(
                    title = "预约成功",
                    content = "服务：$selectedService\n时间：2025-05-21 09:30\n地址：幸福社区 3 栋 2 单元\n状态：待上门",
                    accentColor = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun HealthScreen(
    records: List<HealthRecord>,
    synced: Boolean,
    onSync: () -> Unit,
    paddingValues: PaddingValues
) {
    val latestRecord = records.firstOrNull()
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SectionTitle("健康监测", "摘要、同步和历史记录更清晰分层") }
        item {
            HeroCard(
                eyebrow = "今日健康",
                title = latestRecord?.text ?: "暂无健康记录",
                description = latestRecord?.let { "最近记录时间：${it.date}，当前状态：${it.level}" }
                    ?: "完成一次同步或录入后，这里会展示真实健康摘要。"
            )
        }
        item {
            Button(
                onClick = onSync,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text("模拟同步设备数据")
            }
        }
        if (synced) {
            item {
                InfoCard(
                    title = "同步完成",
                    content = "已写入 1 条模拟数据，并完成阈值判断。",
                    accentColor = MaterialTheme.colorScheme.secondary
                )
            }
        }
        item { SectionTitle("历史记录", "颜色和标签帮助快速识别状态") }
        if (records.isEmpty()) {
            item {
                InfoCard("暂无记录", "后端当前没有健康记录，点击上方按钮可写入一条模拟数据。", MaterialTheme.colorScheme.secondary)
            }
        }
        items(records) { record ->
            HealthRecordCard(record)
        }
    }
}

@Composable
private fun EmergencyScreen(
    sosSent: Boolean,
    onTriggerSos: () -> Unit,
    paddingValues: PaddingValues
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "紧急求助",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "需要帮助时，一键发起求助",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = "系统会同步提醒家属、社区服务中心和平台侧。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
        item { InfoCard("当前位置", "幸福社区 3 栋 2 单元", MaterialTheme.colorScheme.primary) }
        item { InfoCard("求助对象", "绑定家属、社区服务中心、急救机构", MaterialTheme.colorScheme.secondary) }
        item { InfoCard("健康摘要", "高血压病史，近期血压偏高，需尽快处理", MaterialTheme.colorScheme.error) }
        item {
            Button(
                onClick = onTriggerSos,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("立即发起一键求助")
            }
        }
        if (sosSent) {
            item {
                InfoCard(
                    title = "求助已触发",
                    content = "已发送通知给家属与平台，警报已开启（演示）。",
                    accentColor = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun MessageScreen(
    messages: List<MessageItem>,
    paddingValues: PaddingValues
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { SectionTitle("消息中心", "时间、标题与摘要分层展示") }
        items(messages) { message ->
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = message.title,
                            style = MaterialTheme.typography.titleSmall
                        )
                        PillLabel(
                            text = message.time,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = message.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    sessionName: String,
    account: String,
    roleLabel: String,
    emergencyContact: String,
    largeFontEnabled: Boolean,
    onLargeFontChanged: (Boolean) -> Unit,
    paddingValues: PaddingValues
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroCard(
                eyebrow = "个人中心",
                title = sessionName,
                description = "账号信息、角色信息和适老化设置统一放在这里。"
            )
        }
        item { InfoCard("账号", account, MaterialTheme.colorScheme.primary) }
        item { InfoCard("角色", roleLabel, MaterialTheme.colorScheme.secondary) }
        item { InfoCard("紧急联系人", emergencyContact, MaterialTheme.colorScheme.primary) }
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("大字体模式", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "开启后会整体放大标题和正文，提升可读性。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = largeFontEnabled, onCheckedChange = onLargeFontChanged)
                }
            }
        }
    }
}

@Composable
private fun AdminScreen(cards: List<InfoCardData>, paddingValues: PaddingValues) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroCard(
                eyebrow = "管理中心",
                title = "运营待办一目了然",
                description = "把审核、异常订单和公告管理集中展示，减少页面信息堆叠。"
            )
        }
        items(cards) { card ->
            InfoCard(card.title, card.content, accentColorForTitle(card.title))
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun HeroCard(
    eyebrow: String,
    title: String,
    description: String
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PillLabel(
                text = eyebrow,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                contentColor = MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
private fun HealthRecordCard(record: HealthRecord) {
    val accentColor = when {
        record.level.contains("异常") -> MaterialTheme.colorScheme.error
        record.level.contains("偏高") -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .padding(top = 2.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = CircleShape,
                    color = accentColor
                ) {}
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(record.date, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = record.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PillLabel(
                text = record.level,
                containerColor = accentColor.copy(alpha = 0.14f),
                contentColor = accentColor
            )
        }
    }
}

@Composable
private fun InfoCard(title: String, content: String, accentColor: Color) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
                PillLabel(
                    text = "重点",
                    containerColor = accentColor.copy(alpha = 0.12f),
                    contentColor = accentColor
                )
            }
            Text(
                text = content,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PillLabel(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = contentColor
        )
    }
}

private fun tabIcon(tabId: TabId): ImageVector = when (tabId) {
    TabId.HOME -> Icons.Outlined.Home
    TabId.BOOKING -> Icons.Outlined.CalendarMonth
    TabId.HEALTH -> Icons.Outlined.FavoriteBorder
    TabId.EMERGENCY -> Icons.Outlined.WarningAmber
    TabId.CHAT -> Icons.Outlined.ChatBubbleOutline
    TabId.MESSAGE -> Icons.Outlined.NotificationsNone
    TabId.PROFILE -> Icons.Outlined.PersonOutline
    TabId.ADMIN -> Icons.Outlined.DashboardCustomize
}

private fun roleHomeTitle(session: UserSession): String = when (session.role) {
    UserRole.ELDER -> "${session.displayName}，今天也保持安心生活"
    UserRole.FAMILY -> "随时掌握家中老人的服务和健康状态"
    UserRole.STAFF -> "今天的服务任务已经为你准备好"
    UserRole.ADMIN -> "平台运营与待办情况一目了然"
}

private fun roleHomeDescription(role: UserRole): String = when (role) {
    UserRole.ELDER -> "首页聚合了健康摘要、待办服务与紧急求助入口，重要信息更集中、更容易看清。"
    UserRole.FAMILY -> "重点展示老人状态、异常提醒、最近预约和求助事件，帮助家属快速联动处理。"
    UserRole.STAFF -> "重点展示待处理任务、最近沟通和服务提醒，适合服务人员快速开始工作。"
    UserRole.ADMIN -> "重点展示审核待办、平台统计和关键运营信息，便于管理员集中处理。"
}

private fun accentColorForTitle(title: String): Color = when {
    title.contains("异常") || title.contains("求助") -> Color(0xFFD64545)
    title.contains("健康") || title.contains("提醒") -> Color(0xFF2D8C8A)
    else -> Color(0xFF2F6BFF)
}
