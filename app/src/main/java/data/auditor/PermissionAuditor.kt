package com.agentwatch.app.data.auditor

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.view.accessibility.AccessibilityManager
import com.agentwatch.app.domain.model.AppRisk
import com.agentwatch.app.domain.model.RiskLevel
import com.agentwatch.app.domain.model.RiskReason
import java.util.Locale

data class AuditAppInfo(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean,
    val requestedPermissions: List<String>,
    val highRiskPermissions: List<String>,
    val accessibilityEnabled: Boolean,
    val accessibilityCapabilities: List<String>,
    val isAiAgent: Boolean,
    val backgroundUsageMillis: Long
)

class PermissionAuditor(private val context: Context) {

    private val pm: PackageManager = context.packageManager
    private val am: AccessibilityManager =
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager

    private val knownAiKeywords = listOf(
        "chatgpt", "openai", "copilot", "gemini", "claude",
        "perplexity", "poe", "ai", "assistant", "agent"
    )

    fun scanInstalledApps(): List<AuditAppInfo> {
        val enabledAccessibilityServices = getEnabledAccessibilityServiceMap()
        val usageStatsMap = getBackgroundUsageStatsMap()

        val packages = try {
            pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        } catch (e: Exception) {
            emptyList()
        }

        return packages.mapNotNull { pkg ->
            val appInfo = pkg.applicationInfo ?: return@mapNotNull null
            // 排除 AgentWatch 本身
            if (pkg.packageName == context.packageName) return@mapNotNull null

            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

            // 只針對非系統 App 做深度資安稽核 (或是已更新的系統 App)
            if (isSystem) return@mapNotNull null

            val appName = try {
                pm.getApplicationLabel(appInfo).toString()
            } catch (e: Exception) {
                pkg.packageName
            }

            val requestedPerms = pkg.requestedPermissions?.toList() ?: emptyList()
            val highRiskPerms = checkHighRiskPermissions(requestedPerms)

            val accessibilityInfo = enabledAccessibilityServices[pkg.packageName]
            val isAccessibilityEnabled = accessibilityInfo != null
            val accessibilityCaps = accessibilityInfo ?: emptyList()

            val isAiAgent = isAiAgentApp(pkg.packageName, appName)
            val bgTime = usageStatsMap[pkg.packageName] ?: 0L

            AuditAppInfo(
                packageName = pkg.packageName,
                appName = appName,
                isSystemApp = false,
                requestedPermissions = requestedPerms,
                highRiskPermissions = highRiskPerms,
                accessibilityEnabled = isAccessibilityEnabled,
                accessibilityCapabilities = accessibilityCaps,
                isAiAgent = isAiAgent,
                backgroundUsageMillis = bgTime
            )
        }
    }

    private fun checkHighRiskPermissions(permissions: List<String>): List<String> {
        val result = mutableListOf<String>()
        if (permissions.contains("android.permission.BIND_ACCESSIBILITY_SERVICE")) {
            result.add("無障礙服務 (BIND_ACCESSIBILITY_SERVICE)")
        }
        if (permissions.contains("android.permission.READ_SMS") ||
            permissions.contains("android.permission.RECEIVE_SMS")
        ) {
            result.add("簡訊讀取 (READ_SMS / RECEIVE_SMS)")
        }
        if (permissions.contains("android.permission.READ_CONTACTS")) {
            result.add("通訊錄讀取 (READ_CONTACTS)")
        }
        if (permissions.contains("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE")) {
            result.add("通知監聽服務 (NOTIFICATION_LISTENER)")
        }
        return result
    }

    /** 取得目前啟用無障礙服務的 App 及其權限能力 */
    private fun getEnabledAccessibilityServiceMap(): Map<String, List<String>> {
        val resultMap = mutableMapOf<String, MutableList<String>>()
        try {
            val enabledServices =
                am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            for (service in enabledServices) {
                val pkgName = service.resolveInfo.serviceInfo.packageName
                val capabilities = resultMap.getOrPut(pkgName) { mutableListOf() }

                if ((service.capabilities and AccessibilityServiceInfo.CAPABILITY_CAN_RETRIEVE_WINDOW_CONTENT) != 0) {
                    capabilities.add("擷取畫面內容")
                }
                if ((service.capabilities and AccessibilityServiceInfo.CAPABILITY_CAN_PERFORM_GESTURES) != 0) {
                    capabilities.add("自動執行手勢點擊")
                }
                if ((service.capabilities and AccessibilityServiceInfo.CAPABILITY_CAN_REQUEST_FILTER_KEY_EVENTS) != 0) {
                    capabilities.add("攔截按鍵事件")
                }
                if (capabilities.isEmpty()) {
                    capabilities.add("基本輔助服務")
                }
            }
        } catch (e: Exception) {
            // 系統 API 例外保護
        }
        return resultMap
    }

    /** 透過 UsageStatsManager 查詢近 24 小時 App 背景使用時間 */
    private fun getBackgroundUsageStatsMap(): Map<String, Long> {
        val map = mutableMapOf<String, Long>()
        try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            val endTime = System.currentTimeMillis()
            val startTime = endTime - 24 * 60 * 60 * 1000
            val stats = usm?.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startTime, endTime)
            stats?.forEach { usage ->
                map[usage.packageName] = usage.totalTimeInForeground
            }
        } catch (e: Exception) {
            // UsageStats 權限未開啟時回傳空 Map
        }
        return map
    }

    /** 根據 packageName 與 appName 判斷是否屬於常見 AI 助理或 AI 代理應用 */
    private fun isAiAgentApp(packageName: String, appName: String): Boolean {
        val lowerPkg = packageName.lowercase(Locale.ROOT)
        val lowerName = appName.lowercase(Locale.ROOT)
        return knownAiKeywords.any { keyword ->
            lowerPkg.contains(keyword) || lowerName.contains(keyword)
        }
    }
}
