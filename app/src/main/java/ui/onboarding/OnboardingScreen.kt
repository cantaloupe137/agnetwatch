package com.agentwatch.app.ui.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VpnLock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    elderMode: Boolean,
    onGrantNotificationAccess: () -> Unit,
    onGrantUsageStatsAccess: () -> Unit,
    onGrantVpnPermission: () -> Unit,
    onComplete: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (elderMode) "權限設定指引" else "權限引導精靈") }
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp) {
                Button(
                    onClick = onComplete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(if (elderMode) 76.dp else 56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        if (elderMode) "設定完成，開始保護" else "完成設定並進入首頁",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        if (elderMode) "100% 不上傳任何資料" else "100% 本機資安守護（Zero-Cloud）",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "AgentWatch 所有偵測、分析與連線封鎖皆在您的手機端完成。我們絕對不會將您的個人隱私、通知或驗證碼上傳至任何雲端伺服器。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            PermissionStepCard(
                icon = Icons.Default.NotificationsActive,
                title = if (elderMode) "1. 簡訊驗證碼感知" else "1. 通知存取權 (Notification Listener)",
                description = "用於在記憶體中比對收到的簡訊驗證碼與 30 秒高警戒連線。內容僅在記憶體留存 30 秒，嚴禁寫入任何檔案。",
                actionText = if (elderMode) "前往開啟通知權限" else "授權通知存取權",
                elderMode = elderMode,
                onAction = onGrantNotificationAccess
            )

            PermissionStepCard(
                icon = Icons.Default.Security,
                title = if (elderMode) "2. 檢查 App 背景活動" else "2. 使用情況存取權 (UsageStats)",
                description = "用於檢查第三方 App 的背景活動頻率與存取行為，辨識異常常駐木馬。",
                actionText = if (elderMode) "前往開啟存取權" else "授權使用情況存取",
                elderMode = elderMode,
                onAction = onGrantUsageStatsAccess
            )

            PermissionStepCard(
                icon = Icons.Default.VpnLock,
                title = if (elderMode) "3. 本機網路防護牆" else "3. 本機 VPN 封鎖連線 (VpnService)",
                description = "建立本機防火牆攔截與封鎖高風險 App 對外連線。僅解析 IP/Domain 標頭，不解密內容也不會傳出手機。",
                actionText = if (elderMode) "開啟本機防護牆" else "啟用本機 VPN",
                elderMode = elderMode,
                onAction = onGrantVpnPermission
            )
        }
    }
}

@Composable
private fun PermissionStepCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionText: String,
    elderMode: Boolean,
    onAction: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedButton(
                onClick = onAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (elderMode) 60.dp else 48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(actionText, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
