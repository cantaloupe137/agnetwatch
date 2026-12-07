package com.agentwatch.app.data.notification

import java.util.concurrent.atomic.AtomicLong

/**
 * 記憶體驗證碼高警戒時間窗管理器 (30 秒規則)
 * 嚴禁將驗證碼或通知內容寫入本地檔案、SQLite、SharedPreferences 或任何持久化儲存。
 */
object OtpTimeWindowManager {

    private const val WINDOW_DURATION_MS = 30_000L // 30 秒高警戒時間窗

    private val lastOtpTimestamp = AtomicLong(0L)

    /** 當偵測到驗證碼通知時更新時間戳記 */
    fun recordOtpDetected() {
        lastOtpTimestamp.set(System.currentTimeMillis())
    }

    /** 判斷目前是否處於 30 秒高警戒時間窗內 */
    fun isWithin30sWindow(): Boolean {
        val lastTime = lastOtpTimestamp.get()
        if (lastTime == 0L) return false

        val elapsed = System.currentTimeMillis() - lastTime
        if (elapsed > WINDOW_DURATION_MS) {
            // 超過 30 秒自動觸發記憶體清理
            lastOtpTimestamp.compareAndSet(lastTime, 0L)
            return false
        }
        return true
    }

    /** 手動觸發記憶體清理 */
    fun clearMemory() {
        lastOtpTimestamp.set(0L)
    }

    /** 取得剩餘高警戒秒數（主要用於測試與診斷） */
    fun getRemainingSeconds(): Int {
        val lastTime = lastOtpTimestamp.get()
        if (lastTime == 0L) return 0
        val elapsed = System.currentTimeMillis() - lastTime
        val remaining = (WINDOW_DURATION_MS - elapsed) / 1000L
        return if (remaining > 0) remaining.toInt() else 0
    }
}
