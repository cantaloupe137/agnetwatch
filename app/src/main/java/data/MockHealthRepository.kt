package com.agentwatch.app.data

import com.agentwatch.app.domain.model.*
import com.agentwatch.app.domain.repository.HealthRepository
import kotlinx.coroutines.delay

/** Step 1 假資料。Step 2 起會由真實的 PackageManager 等實作取代。 */
class MockHealthRepository : HealthRepository {

    private var state = HealthCheckResult(lastCheckTimeMillis = null, apps = sample())

    override fun current() = state

    override suspend fun runHealthCheck(): HealthCheckResult {
        delay(1500) // 模擬掃描
        state = state.copy(lastCheckTimeMillis = System.currentTimeMillis())
        return state
    }

    override suspend fun setBlocked(packageName: String, blocked: Boolean): HealthCheckResult {
        state = state.copy(apps = state.apps.map {
            if (it.packageName == packageName) it.copy(isBlocked = blocked) else it
        })
        return state
    }

    private fun sample() = listOf(
        AppRisk(
            packageName = "com.example.fastassist",
            appName = "快捷小幫手",
            level = RiskLevel.HIGH,
            reasons = listOf(
                RiskReason("已啟用無障礙服務（可讀取畫面、執行手勢）", "這個 App 可以看到您的畫面，還能代替您點按鈕"),
                RiskReason("剛連往非主流海外網域 unknown-host.example.net", "剛剛偷偷連到國外不明的網站")
            ),
            explanation = "此 App 可讀取畫面並代點按鈕，且剛在背景連往未知伺服器，與常見盜帳木馬手法相同。",
            highRiskPermissions = listOf("無障礙服務", "讀取簡訊"),
            accessibilityEnabled = true,
            isAiAgent = false
        ),
        AppRisk(
            packageName = "com.example.aiagent",
            appName = "AI 語音助理",
            level = RiskLevel.HIGH,
            reasons = listOf(
                RiskReason("屬於 AI 代理清單，且具通知存取權", "這是 AI 助理，而且能看到您的通知"),
                RiskReason("收到驗證碼通知後 30 秒內發起對外連線", "收到驗證碼後馬上連到網路")
            ),
            explanation = "此 App 在您收到驗證碼的幾秒內就連上網路，驗證碼可能被偷偷傳出去。",
            highRiskPermissions = listOf("通知存取權"),
            accessibilityEnabled = false,
            isAiAgent = true
        ),
        AppRisk(
            packageName = "com.example.weather",
            appName = "天氣通",
            level = RiskLevel.CAUTION,
            reasons = listOf(
                RiskReason("具讀取聯絡人權限，且背景活動頻繁", "可以讀取您的通訊錄，而且常在背景執行")
            ),
            explanation = "天氣 App 通常不需要讀取通訊錄，建議到設定關閉這項權限。",
            highRiskPermissions = listOf("讀取聯絡人"),
            accessibilityEnabled = false,
            isAiAgent = false
        ),
        AppRisk(
            packageName = "com.example.torch",
            appName = "手電筒 Plus",
            level = RiskLevel.CAUTION,
            reasons = listOf(
                RiskReason("具通知存取權", "可以看到您收到的所有通知")
            ),
            explanation = "手電筒不需要看通知內容，請確認您是否真的需要開啟這項權限。",
            highRiskPermissions = listOf("通知存取權"),
            accessibilityEnabled = false,
            isAiAgent = false
        ),
        AppRisk(
            packageName = "com.example.ledger",
            appName = "記帳本",
            level = RiskLevel.NORMAL,
            reasons = emptyList(),
            explanation = "未發現異常行為。",
            highRiskPermissions = emptyList(),
            accessibilityEnabled = false,
            isAiAgent = false
        )
    )
}
