package com.agentwatch.app.domain.model

/**
 * 連線紀錄模型（本機 VPN 攔截層解析用）
 * 僅記錄目標 IP/域名、UID 與時間，不包含連線內容
 */
data class ConnectionLog(
    val packageName: String,
    val destinationHost: String,
    val destinationPort: Int = 443,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isUnfamiliarForeignHost: Boolean = false
)
