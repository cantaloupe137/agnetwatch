package com.agentwatch.app.domain.model

enum class RiskLevel(val label: String, val plainLabel: String) {
    HIGH("高風險", "很危險"),
    CAUTION("注意", "要小心"),
    NORMAL("正常", "安全")
}

/** 一條風險原因：technical 給一般模式，plain 給長輩簡易模式 */
data class RiskReason(val technical: String, val plain: String)

data class AppRisk(
    val packageName: String,
    val appName: String,
    val level: RiskLevel,
    val reasons: List<RiskReason>,
    /** 白話「為什麼危險」說明 */
    val explanation: String,
    val highRiskPermissions: List<String>,
    val accessibilityEnabled: Boolean,
    val isAiAgent: Boolean,
    val isBlocked: Boolean = false
)

data class HealthCheckResult(
    val lastCheckTimeMillis: Long?,
    val apps: List<AppRisk>
) {
    val highCount get() = apps.count { it.level == RiskLevel.HIGH }
    val cautionCount get() = apps.count { it.level == RiskLevel.CAUTION }
    val normalCount get() = apps.count { it.level == RiskLevel.NORMAL }
}
