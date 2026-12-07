package com.agentwatch.app.data.firewall

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

object VpnConflictDetector {

    /**
     * 檢查系統目前是否有其他第三方 VPN 正在運作
     * 如果有，VpnService 啟動時可能會產生衝突
     */
    fun isOtherVpnActive(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false

        return caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
    }

    /** 取得衝突提示文字 (友善提醒不影響模組 A 權限稽核) */
    fun getConflictTipMessage(): String {
        return "檢測到手機已開啟其他 VPN 服務。AgentWatch 已自動保護「模組 A 權限與無障礙掃描」繼續正常運作。若要啟用本機防火牆一鍵封鎖功能，請暫時停用其他 VPN 軟體。"
    }
}
