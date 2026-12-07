package com.agentwatch.app.data.notification

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OtpTimeWindowManagerTest {

    @Before
    fun setUp() {
        OtpTimeWindowManager.clearMemory()
    }

    @After
    fun tearDown() {
        OtpTimeWindowManager.clearMemory()
    }

    @Test
    fun testRecordOtpDetected_activatesWindow() {
        assertFalse(OtpTimeWindowManager.isWithin30sWindow())

        // 模擬接收到驗證碼通知
        OtpTimeWindowManager.recordOtpDetected()

        // 應立即啟動 30 秒高警戒時間窗
        assertTrue(OtpTimeWindowManager.isWithin30sWindow())
        assertTrue(OtpTimeWindowManager.getRemainingSeconds() > 0)
    }

    @Test
    fun testClearMemory_resetsWindow() {
        OtpTimeWindowManager.recordOtpDetected()
        assertTrue(OtpTimeWindowManager.isWithin30sWindow())

        // 觸發記憶體清理
        OtpTimeWindowManager.clearMemory()

        // 高警戒時間窗應歸零並關閉
        assertFalse(OtpTimeWindowManager.isWithin30sWindow())
        assertEquals(0, OtpTimeWindowManager.getRemainingSeconds())
    }
}
