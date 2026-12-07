package com.agentwatch.app.domain.repository

import com.agentwatch.app.domain.model.HealthCheckResult

interface HealthRepository {
    suspend fun runHealthCheck(): HealthCheckResult
    suspend fun setBlocked(packageName: String, blocked: Boolean): HealthCheckResult
    fun current(): HealthCheckResult
}
