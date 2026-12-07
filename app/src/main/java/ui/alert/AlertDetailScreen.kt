package com.agentwatch.app.ui.alert

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.agentwatch.app.domain.model.AppRisk
import com.agentwatch.app.ui.theme.RiskRed
import com.agentwatch.app.ui.theme.riskColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertDetailScreen(
    app: AppRisk?,
    elder: Boolean,
    onBack: () -> Unit,
    onToggleBlock: (Boolean) -> Unit
) {
    var showMore by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (elder) "警告說明" else "告警詳情") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        if (app == null) {
            Box(Modifier.padding(padding).padding(16.dp)) { Text("找不到這個 App") }
            return@Scaffold
        }
        val color = riskColor(app.level)
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(app.appName, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Surface(color = color, shape = RoundedCornerShape(50)) {
                    Text(
                        if (elder) app.level.plainLabel else app.level.label,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        color = Color.White, style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            SectionCard("觸發原因") {
                if (app.reasons.isEmpty()) Text("沒有發現異常")
                app.reasons.forEach {
                    Text("• " + if (elder) it.plain else it.technical,
                        style = MaterialTheme.typography.bodyLarge)
                }
            }

            SectionCard("為什麼危險？") {
                Text(app.explanation, style = MaterialTheme.typography.bodyLarge)
            }

            if (!elder && app.highRiskPermissions.isNotEmpty()) {
                SectionCard("具備的高風險權限") {
                    Text(app.highRiskPermissions.joinToString("、"))
                }
            }

            val btnHeight = if (elder) 80.dp else 56.dp
            Button(
                onClick = { onToggleBlock(!app.isBlocked) },
                modifier = Modifier.fillMaxWidth().height(btnHeight),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (app.isBlocked) Color.DarkGray else RiskRed,
                    contentColor = Color.White
                )
            ) {
                Text(
                    when {
                        app.isBlocked -> "已封鎖（點一下解除）"
                        elder -> "禁止這個 App 上網"
                        else -> "一鍵封鎖連線"
                    },
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = { showMore = true },
                modifier = Modifier.fillMaxWidth().height(btnHeight),
                shape = RoundedCornerShape(16.dp)
            ) { Text("了解更多", style = MaterialTheme.typography.titleMedium) }

            Text(
                "※ 目前為示範資料，封鎖功能會在後續步驟接上本機 VPN。",
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (showMore) {
            AlertDialog(
                onDismissRequest = { showMore = false },
                confirmButton = { TextButton(onClick = { showMore = false }) { Text("知道了") } },
                title = { Text("建議怎麼做") },
                text = {
                    Text("1. 先封鎖這個 App 的網路連線。\n2. 到手機「設定」檢查並關閉不必要的權限。\n3. 若您不認得這個 App，建議直接解除安裝。\n4. 所有檢查都只在您的手機上進行，不會上傳任何資料。")
                }
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}
