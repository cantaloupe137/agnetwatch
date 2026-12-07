package com.agentwatch.app.data.repository

import android.content.Context
import com.agentwatch.app.data.auditor.PermissionAuditor
import com.agentwatch.app.data.firewall.ConnectionTracker
import com.agentwatch.app.data.firewall.LocalVpnService
import com.agentwatch.app.domain.model.HealthCheckResult
import com.agentwatch.app.domain.repository.HealthRepository
import com.agentwatch.app.domain.usecase.AuditPermissionsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HealthRepositoryImpl(
    private val context: Context,
    private val auditUseCase: AuditPermissionsUseCase = AuditPermissionsUseCase(PermissionAuditor(context))
) : HealthRepository {

    private var currentState = HealthCheckResult(
        lastCheckTimeMillis = null,
        apps = emptyList()
    )

    private val blockedPackages = mutableSetOf<String>()

    override fun current(): HealthCheckResult = currentState

    override suspend fun runHealthCheck(): HealthCheckResult = withContext(Dispatchers.IO) {
        // 傳入本機 VPN 攔截到的連線紀錄進行規則比對
        val recentConnections = ConnectionTracker.getAllRecentConnections()
        val scannedApps = auditUseCase.execute(recentConnectionLogs = recentConnections)

        val mergedApps = scannedApps.map { app ->
            if (blockedPackages.contains(app.packageName)) {
                app.copy(isBlocked = true)
            } else {
                app
            }
        }

        currentState = HealthCheckResult(
            lastCheckTimeMillis = System.currentTimeMillis(),
            apps = mergedApps
        )
        currentState
    }

    override suspend fun setBlocked(packageName: String, blocked: Boolean): HealthCheckResult = withContext(Dispatchers.Default) {
        if (blocked) {
            blockedPackages.add(packageName)
        } else {
            blockedPackages.remove(packageName)
        }

        // 同步更新本機 VPN 防火牆的封鎖 App 清單 (一鍵封鎖)
        LocalVpnService.setBlockedPackages(blockedPackages)

        val updatedApps = currentState.apps.map { app ->
            if (app.packageName == packageName) {
                app.copy(isBlocked = blocked)
            } else {
                app
            }
        }

        currentState = currentState.copy(apps = updatedApps)
        currentState
    }
}
