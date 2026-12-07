package com.agentwatch.app.data.rule

import com.agentwatch.app.data.auditor.AuditAppInfo
import com.agentwatch.app.domain.model.AppRisk
import com.agentwatch.app.domain.model.ConnectionLog
import com.agentwatch.app.domain.model.RiskLevel
import com.agentwatch.app.domain.model.RiskReason

class RiskRuleEngine {

    fun evaluate(
        app: AuditAppInfo,
        isWithinOtpWindow: Boolean,
        recentConnections: List<ConnectionLog> = emptyList()
    ): AppRisk {
        val reasons = mutableListOf<RiskReason>()
        var level = RiskLevel.NORMAL

        val hasUnfamiliarForeignConn = recentConnections.any { it.isUnfamiliarForeignHost }
        val hasAnyConnection = recentConnections.isNotEmpty()

        // 規則 1：高風險規則 1 (ToxicPanda 木馬盜帳特徵)
        // [已啟用無障礙服務] + [連往陌生/非主流海外 IP 或網域]
        val isToxicPandaPattern = app.accessibilityEnabled && hasUnfamiliarForeignConn

        // 規則 2：高風險規則 2 (AI 代理 / 敏感權限 驗證碼外洩特徵)
        // [屬於 AI 代理清單或具高風險權限] + [收到驗證碼通知後 30 秒內發起對外連線]
        val isOtpLeakPattern = (app.isAiAgent || app.highRiskPermissions.isNotEmpty()) &&
                isWithinOtpWindow && hasAnyConnection

        if (isToxicPandaPattern) {
            level = RiskLevel.HIGH
            reasons.add(
                RiskReason(
                    technical = "已啟用無障礙服務（可擷取畫面/點擊手勢），且剛連往陌生海外網域 (${recentConnections.firstOrNull { it.isUnfamiliarForeignHost }?.destinationHost ?: "unknown"})",
                    plain = "這個 App 可以看您的螢幕代替您點按鈕，而且偷偷連線到國外不明網站"
                )
            )
        }

        if (isOtpLeakPattern) {
            level = RiskLevel.HIGH
            reasons.add(
                RiskReason(
                    technical = "屬於 AI 代理或具高風險權限，且在收到驗證碼通知後 30 秒內發起對外連線",
                    plain = "收到驗證碼簡訊後 30 秒內，這個 App 立刻連上網路"
                )
            )
        }

        // 基本無障礙服務評估
        if (app.accessibilityEnabled && !isToxicPandaPattern) {
            level = RiskLevel.HIGH
            val capsText = if (app.accessibilityCapabilities.isNotEmpty()) {
                "（${app.accessibilityCapabilities.joinToString("、")}）"
            } else ""
            reasons.add(
                RiskReason(
                    technical = "已啟用系統無障礙服務$capsText",
                    plain = "這個 App 可以看到您的螢幕畫面，還能代替您自動點按鈕"
                )
            )
        }

        // 高風險權限評估
        if (app.highRiskPermissions.isNotEmpty() && level != RiskLevel.HIGH) {
            level = RiskLevel.CAUTION
            app.highRiskPermissions.forEach { perm ->
                reasons.add(
                    RiskReason(
                        technical = "具備高風險權限：$perm",
                        plain = "這個 App 具備敏感的「$perm」權限"
                    )
                )
            }
        }

        // 白話解說生成
        val explanation = PlainLanguageExplainer.buildExplanation(
            appName = app.appName,
            level = level,
            isToxicPandaPattern = isToxicPandaPattern,
            isOtpLeakPattern = isOtpLeakPattern,
            accessibilityEnabled = app.accessibilityEnabled,
            highRiskPermissions = app.highRiskPermissions
        )

        return AppRisk(
            packageName = app.packageName,
            appName = app.appName,
            level = level,
            reasons = reasons,
            explanation = explanation,
            highRiskPermissions = app.highRiskPermissions,
            accessibilityEnabled = app.accessibilityEnabled,
            isAiAgent = app.isAiAgent,
            isBlocked = false
        )
    }
}
