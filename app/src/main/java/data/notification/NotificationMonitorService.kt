package com.agentwatch.app.data.notification

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class NotificationMonitorService : NotificationListenerService() {

    private val otpKeywords = listOf(
        "驗證碼", "動態密碼", "OTP", "code", "verification", "密碼", "認證碼"
    )

    private val otpNumberRegex = Regex("""\b\d{4,8}\b""")

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        // 排除來自 AgentWatch 本身的通知
        if (sbn.packageName == packageName) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""

        val combinedContent = "$title $text $bigText"

        if (isOtpNotification(combinedContent)) {
            // 在記憶體中註記 30 秒高警戒時間窗 (絕不上傳、不存檔、不寫入 DB/Disk)
            OtpTimeWindowManager.recordOtpDetected()
        }
    }

    /** 判斷通知內容是否包含驗證碼/OTP特徵與4~8位數字 */
    private fun isOtpNotification(content: String): Boolean {
        if (content.isBlank()) return false

        val containsKeyword = otpKeywords.any { keyword ->
            content.contains(keyword, ignoreCase = true)
        }
        val containsDigits = otpNumberRegex.containsMatchIn(content)

        return containsKeyword && containsDigits
    }
}
