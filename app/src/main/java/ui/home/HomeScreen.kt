package com.agentwatch.app.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.agentwatch.app.domain.model.AppRisk
import com.agentwatch.app.domain.model.HealthCheckResult
import com.agentwatch.app.ui.theme.riskColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: UiState,
    onScan: () -> Unit,
    onElderModeChange: (Boolean) -> Unit,
    onAppClick: (String) -> Unit,
    onOpenOnboarding: () -> Unit
) {
    val elder = state.elderMode
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (elder) "手機安全檢查" else "AgentWatch 手機健檢") },
                actions = {
                    IconButton(onClick = onOpenOnboarding) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = "權限設定"
                        )
                    }
                    Text("長輩模式", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.width(4.dp))
                    Switch(checked = elder, onCheckedChange = onElderModeChange)
                    Spacer(Modifier.width(12.dp))
                }
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp) {
                Button(
                    onClick = onScan,
                    enabled = !state.isScanning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(if (elder) 80.dp else 56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (state.isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 3.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(12.dp))
                        Text("檢查中…", style = MaterialTheme.typography.titleMedium)
                    } else {
                        Text(
                            if (elder) "按這裡檢查手機" else "一鍵健檢",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SummaryCard(state.result, elder, onOpenOnboarding) }
            val sorted = state.result.apps.sortedBy { it.level.ordinal }
            items(sorted, key = { it.packageName }) { app ->
                AppRow(app, elder) { onAppClick(app.packageName) }
            }
        }
    }
}

@Composable
private fun SummaryCard(result: HealthCheckResult, elder: Boolean, onOpenOnboarding: () -> Unit) {
    val time = result.lastCheckTimeMillis?.let {
        SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.TAIWAN).format(Date(it))
    } ?: "尚未檢查"
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("上次健檢：$time", style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onOpenOnboarding) {
                    Text(if (elder) "權限設定" else "權限設定精靈")
                }
            }
            Text(
                when {
                    result.highCount > 0 ->
                        if (elder) "發現 ${result.highCount} 個很危險的 App" else "發現 ${result.highCount} 個高風險 App"
                    result.cautionCount > 0 -> "有 ${result.cautionCount} 個 App 需要留意"
                    else -> "目前一切正常"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = when {
                    result.highCount > 0 -> riskColor(com.agentwatch.app.domain.model.RiskLevel.HIGH)
                    result.cautionCount > 0 -> riskColor(com.agentwatch.app.domain.model.RiskLevel.CAUTION)
                    else -> riskColor(com.agentwatch.app.domain.model.RiskLevel.NORMAL)
                }
            )
            Text(
                "高風險 ${result.highCount}　注意 ${result.cautionCount}　正常 ${result.normalCount}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun AppRow(app: AppRisk, elder: Boolean, onClick: () -> Unit) {
    val color = riskColor(app.level)
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(app.appName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val first = app.reasons.firstOrNull()
                Text(
                    first?.let { if (elder) it.plain else it.technical } ?: app.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2
                )
                if (app.isBlocked) {
                    Text("已封鎖對外連線", style = MaterialTheme.typography.labelMedium, color = color)
                }
            }
            Spacer(Modifier.width(12.dp))
            Surface(color = color, shape = RoundedCornerShape(50)) {
                Text(
                    if (elder) app.level.plainLabel else app.level.label,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = androidx.compose.ui.graphics.Color.White
                )
            }
        }
    }
}
