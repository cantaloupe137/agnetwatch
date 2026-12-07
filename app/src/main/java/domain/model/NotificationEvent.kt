package com.agentwatch.app.domain.model

/**
 * 驗證碼通知感知事件模型
 * 核心原則：只包含時間戳記，絕對不包含通知內容或驗證碼文字（100% 隱私與資料不落地）
 */
data class OtpAlertEvent(
    val timestampMillis: Long = System.currentTimeMillis()
)
