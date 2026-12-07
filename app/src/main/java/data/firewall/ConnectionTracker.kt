package com.agentwatch.app.data.firewall

import com.agentwatch.app.domain.model.ConnectionLog
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * 記憶體連線紀錄追蹤器
 * 僅在記憶體中維護近期對外連線 IP/域名（不解密與留存封包內容）
 */
object ConnectionTracker {

    private const val MAX_LOG_AGE_MS = 10 * 60 * 1000L // 10 分鐘滑動時間窗

    private val connectionMap = ConcurrentHashMap<String, CopyOnWriteArrayList<ConnectionLog>>()

    /** 紀錄特定 App 的對外連線標頭 */
    fun recordConnection(
        packageName: String,
        destinationHost: String,
        isUnfamiliarForeignHost: Boolean = false
    ) {
        val now = System.currentTimeMillis()
        val logs = connectionMap.getOrPut(packageName) { CopyOnWriteArrayList() }
        logs.add(
            ConnectionLog(
                packageName = packageName,
                destinationHost = destinationHost,
                timestampMillis = now,
                isUnfamiliarForeignHost = isUnfamiliarForeignHost
            )
        )
        cleanExpiredLogs(now)
    }

    /** 取得特定 App 近期的連線紀錄 */
    fun getRecentConnections(packageName: String): List<ConnectionLog> {
        val now = System.currentTimeMillis()
        cleanExpiredLogs(now)
        return connectionMap[packageName]?.toList() ?: emptyList()
    }

    /** 取得所有 App 近期的連線紀錄對應表 */
    fun getAllRecentConnections(): Map<String, List<ConnectionLog>> {
        val now = System.currentTimeMillis()
        cleanExpiredLogs(now)
        val result = mutableMapOf<String, List<ConnectionLog>>()
        connectionMap.forEach { (pkg, logs) ->
            val validLogs = logs.filter { (now - it.timestampMillis) <= MAX_LOG_AGE_MS }
            if (validLogs.isNotEmpty()) {
                result[pkg] = validLogs
            }
        }
        return result
    }

    /** 清理超過 10 分鐘的舊紀錄 */
    private fun cleanExpiredLogs(now: Long) {
        connectionMap.forEach { (pkg, logs) ->
            logs.removeAll { (now - it.timestampMillis) > MAX_LOG_AGE_MS }
            if (logs.isEmpty()) {
                connectionMap.remove(pkg)
            }
        }
    }

    /** 清除所有記憶體連線紀錄 */
    fun clearAll() {
        connectionMap.clear()
    }
}
