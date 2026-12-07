package com.agentwatch.app.data.firewall

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.InetAddresses
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.annotation.RequiresApi
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.InetSocketAddress

class LocalVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private var isRunning = false
    private var isPowerSaveMode = false
    private var isScreenOn = true

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenOn = false
                }
                Intent.ACTION_SCREEN_ON, Intent.ACTION_PACKAGE_ADDED -> {
                    isScreenOn = true
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addDataScheme("package")
        }
        registerReceiver(screenReceiver, filter)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP) {
            stopVpn()
            return START_NOT_STICKY
        }

        startVpnTunnel()
        return START_STICKY
    }

    private fun startVpnTunnel() {
        if (isRunning) return
        try {
            val builder = Builder()
                .setSession("AgentWatchLocalFirewall")
                .addAddress("10.1.1.1", 24)
                .addRoute("0.0.0.0", 0)
                .setMtu(1500)

            // 不攔截 AgentWatch 本身的網路封包
            builder.addDisallowedApplication(packageName)

            vpnInterface = builder.establish()
            isRunning = true

            // 在背景執行緒中處理 TUN 介面的封包讀寫與一鍵封鎖
            Thread { processVpnPackets() }.start()

        } catch (e: Exception) {
            stopVpn()
        }
    }

    private fun processVpnPackets() {
        val pfd = vpnInterface ?: return
        val inputStream = FileInputStream(pfd.fileDescriptor)
        val outputStream = FileOutputStream(pfd.fileDescriptor)
        val buffer = ByteArray(32767)

        while (isRunning) {
            try {
                val length = inputStream.read(buffer)
                if (length <= 0) {
                    Thread.sleep(10)
                    continue
                }

                // 若處於省電模式且螢幕關閉，則跳過深度標頭解析以節省電量
                if (isPowerSaveMode && !isScreenOn) {
                    outputStream.write(buffer, 0, length)
                    continue
                }

                val packetOwnerUid = getPacketOwnerUid(buffer, length)
                val packageName = getPackageNameForUid(packetOwnerUid)

                // 核心需求：一鍵封鎖 - 若 UID 在封鎖清單內，直接丟棄封包（不上傳、不轉發）
                if (packageName != null && blockedPackages.contains(packageName)) {
                    // 丟棄封包
                    continue
                }

                // 未封鎖封包：解析標頭標記外連 IP/Domain（用於 ToxicPanda 與 30 秒驗證碼連線比對）
                if (packageName != null) {
                    val destHost = extractDestinationHost(buffer, length)
                    if (destHost.isNotBlank()) {
                        val isForeign = isUnfamiliarForeignHost(destHost)
                        ConnectionTracker.recordConnection(
                            packageName = packageName,
                            destinationHost = destHost,
                            isUnfamiliarForeignHost = isForeign
                        )
                    }
                }

                // 正常轉發非封鎖封包
                outputStream.write(buffer, 0, length)

            } catch (e: Exception) {
                // VPN 讀寫保護
                if (!isRunning) break
            }
        }
    }

    private fun getPacketOwnerUid(buffer: ByteArray, length: Int): Int {
        if (length < 28) return -1
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return resolveUidWithConnectivityManager(buffer)
        }
        return -1
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun resolveUidWithConnectivityManager(buffer: ByteArray): Int {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return -1

            // 簡單解析 IP 標頭與 Port
            val protocol = buffer[9].toInt() and 0xFF
            val srcIp = InetAddresses.parseNumericAddress("${buffer[12].toInt() and 0xFF}.${buffer[13].toInt() and 0xFF}.${buffer[14].toInt() and 0xFF}.${buffer[15].toInt() and 0xFF}")
            val destIp = InetAddresses.parseNumericAddress("${buffer[16].toInt() and 0xFF}.${buffer[17].toInt() and 0xFF}.${buffer[18].toInt() and 0xFF}.${buffer[19].toInt() and 0xFF}")

            val srcPort = ((buffer[20].toInt() and 0xFF) shl 8) or (buffer[21].toInt() and 0xFF)
            val destPort = ((buffer[22].toInt() and 0xFF) shl 8) or (buffer[23].toInt() and 0xFF)

            val localSocket = InetSocketAddress(srcIp, srcPort)
            val remoteSocket = InetSocketAddress(destIp, destPort)

            // 使用 Android 10+ 公開 API 進行 UID 連線歸屬辨識
            cm.getConnectionOwnerUid(protocol, localSocket, remoteSocket)
        } catch (e: Exception) {
            -1
        }
    }

    private fun getPackageNameForUid(uid: Int): String? {
        if (uid <= 0) return null
        return try {
            val packages = packageManager.getPackagesForUid(uid)
            packages?.firstOrNull()
        } catch (e: Exception) {
            null
        }
    }

    private fun extractDestinationHost(buffer: ByteArray, length: Int): String {
        if (length < 20) return ""
        return try {
            "${buffer[16].toInt() and 0xFF}.${buffer[17].toInt() and 0xFF}.${buffer[18].toInt() and 0xFF}.${buffer[19].toInt() and 0xFF}"
        } catch (e: Exception) {
            ""
        }
    }

    private fun isUnfamiliarForeignHost(ipOrHost: String): Boolean {
        // 簡單判定是否連往非本地/私人 IP (例如非 192.168.x.x, 10.x.x.x, 127.x.x.x)
        if (ipOrHost.startsWith("192.168.") || ipOrHost.startsWith("10.") || ipOrHost.startsWith("127.")) {
            return false
        }
        return true
    }

    private fun stopVpn() {
        isRunning = false
        try {
            vpnInterface?.close()
        } catch (e: Exception) {
        }
        vpnInterface = null
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(screenReceiver)
        } catch (e: Exception) {
        }
        stopVpn()
    }

    companion object {
        const val ACTION_START = "com.agentwatch.app.START_VPN"
        const val ACTION_STOP = "com.agentwatch.app.STOP_VPN"

        private val blockedPackages = java.util.Collections.synchronizedSet(mutableSetOf<String>())

        fun setBlockedPackages(packages: Set<String>) {
            blockedPackages.clear()
            blockedPackages.addAll(packages)
        }

        fun start(context: Context) {
            val intent = Intent(context, LocalVpnService::class.java).apply {
                action = ACTION_START
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, LocalVpnService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
