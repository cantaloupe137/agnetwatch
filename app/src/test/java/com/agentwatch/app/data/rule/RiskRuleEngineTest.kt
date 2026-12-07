package com.agentwatch.app.data.rule

import com.agentwatch.app.data.auditor.AuditAppInfo
import com.agentwatch.app.domain.model.ConnectionLog
import com.agentwatch.app.domain.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskRuleEngineTest {

    private val ruleEngine = RiskRuleEngine()

    @Test
    fun testToxicPandaTrojanPattern_triggersHighRisk() {
        val toxicPandaApp = AuditAppInfo(
            packageName = "com.malware.toxicpanda",
            appName = "快捷助手",
            isSystemApp = false,
            requestedPermissions = listOf("android.permission.BIND_ACCESSIBILITY_SERVICE"),
            highRiskPermissions = listOf("無障礙服務 (BIND_ACCESSIBILITY_SERVICE)"),
            accessibilityEnabled = true,
            accessibilityCapabilities = listOf("擷取畫面內容", "自動執行手勢點擊"),
            isAiAgent = false,
            backgroundUsageMillis = 5000L
        )

        val suspiciousForeignConnection = listOf(
            ConnectionLog(
                packageName = "com.malware.toxicpanda",
                destinationHost = "45.154.255.10",
                isUnfamiliarForeignHost = true
            )
        )

        // 規則 1 判定：已啟用無障礙服務 + 連往陌生海外 IP
        val risk = ruleEngine.evaluate(
            app = toxicPandaApp,
            isWithinOtpWindow = false,
            recentConnections = suspiciousForeignConnection
        )

        assertEquals(RiskLevel.HIGH, risk.level)
        assertTrue(risk.reasons.any { it.technical.contains("無障礙服務") && it.technical.contains("海外網域") })
        assertTrue(risk.explanation.contains("ToxicPanda"))
    }

    @Test
    fun testAiAgentOtpLeakPattern_triggersHighRisk() {
        val aiAgentApp = AuditAppInfo(
            packageName = "com.example.aiassistant",
            appName = "AI 隨身助理",
            isSystemApp = false,
            requestedPermissions = listOf("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"),
            highRiskPermissions = listOf("通知監聽服務 (NOTIFICATION_LISTENER)"),
            accessibilityEnabled = false,
            accessibilityCapabilities = emptyList(),
            isAiAgent = true,
            backgroundUsageMillis = 12000L
        )

        val activeConnections = listOf(
            ConnectionLog(
                packageName = "com.example.aiassistant",
                destinationHost = "104.18.2.1"
            )
        )

        // 規則 2 判定：AI 代理 + 收到驗證碼通知 30 秒內對外連線
        val risk = ruleEngine.evaluate(
            app = aiAgentApp,
            isWithinOtpWindow = true,
            recentConnections = activeConnections
        )

        assertEquals(RiskLevel.HIGH, risk.level)
        assertTrue(risk.reasons.any { it.technical.contains("30 秒內發起對外連線") })
        assertTrue(risk.explanation.contains("驗證碼"))
    }

    @Test
    fun testNormalApp_returnsNormalRisk() {
        val normalApp = AuditAppInfo(
            packageName = "com.example.calculator",
            appName = "計算機",
            isSystemApp = false,
            requestedPermissions = emptyList(),
            highRiskPermissions = emptyList(),
            accessibilityEnabled = false,
            accessibilityCapabilities = emptyList(),
            isAiAgent = false,
            backgroundUsageMillis = 0L
        )

        val risk = ruleEngine.evaluate(
            app = normalApp,
            isWithinOtpWindow = false,
            recentConnections = emptyList()
        )

        assertEquals(RiskLevel.NORMAL, risk.level)
        assertTrue(risk.reasons.isEmpty())
    }
}
