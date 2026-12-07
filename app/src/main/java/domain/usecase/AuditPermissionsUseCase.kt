package com.agentwatch.app.domain.usecase

import com.agentwatch.app.data.auditor.PermissionAuditor
import com.agentwatch.app.data.notification.OtpTimeWindowManager
import com.agentwatch.app.data.rule.RiskRuleEngine
import com.agentwatch.app.domain.model.AppRisk
import com.agentwatch.app.domain.model.ConnectionLog

class AuditPermissionsUseCase(
    private val permissionAuditor: PermissionAuditor,
    private val ruleEngine: RiskRuleEngine = RiskRuleEngine()
) {

    fun execute(
        recentConnectionLogs: Map<String, List<ConnectionLog>> = emptyMap()
    ): List<AppRisk> {
        val rawApps = permissionAuditor.scanInstalledApps()
        val isOtpWindowActive = OtpTimeWindowManager.isWithin30sWindow()

        return rawApps.map { app ->
            val appConns = recentConnectionLogs[app.packageName] ?: emptyList()
            ruleEngine.evaluate(
                app = app,
                isWithinOtpWindow = isOtpWindowActive,
                recentConnections = appConns
            )
        }
    }
}
