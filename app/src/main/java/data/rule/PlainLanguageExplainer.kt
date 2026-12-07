package com.agentwatch.app.data.rule

import com.agentwatch.app.domain.model.RiskLevel
import com.agentwatch.app.domain.model.RiskReason

object PlainLanguageExplainer {

    fun buildExplanation(
        appName: String,
        level: RiskLevel,
        isToxicPandaPattern: Boolean,
        isOtpLeakPattern: Boolean,
        accessibilityEnabled: Boolean,
        highRiskPermissions: List<String>
    ): String {
        return when {
            isToxicPandaPattern -> {
                "【極高危險】$appName 可以偷偷讀取您的手機螢幕畫面並自動點按鈕，而且剛剛在背景連線至未知的國外網站。這種行為與常見的盜帳號木馬（如 ToxicPanda）完全相同，非常危險，建議立即封鎖或解除安裝！"
            }
            isOtpLeakPattern -> {
                "【極高危險】$appName 在您手機收到簡訊驗證碼後的 30 秒內，突然秘密連線上網。您的驗證碼很有可能已被這款 App 自動讀取並上傳，請立刻關閉連線並注意帳號安全！"
            }
            accessibilityEnabled -> {
                "【高風險】$appName 已開啟手機的「無障礙服務」。惡意軟體常利用這項權限在背景偷看密碼或代點確認按鈕。若這不是您信任的輔助工具，建議立即關閉此權限。"
            }
            highRiskPermissions.isNotEmpty() -> {
                "【注意】$appName 擁有多項敏感權限（如${highRiskPermissions.joinToString("、")}）。請確認您是否真的需要這些權限，避免個人隱私資料被不當存取。"
            }
            else -> {
                "目前未發現異常高風險行為或權限濫用。"
            }
        }
    }
}
