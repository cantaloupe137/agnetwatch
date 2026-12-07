package com.agentwatch.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.agentwatch.app.data.repository.HealthRepositoryImpl
import com.agentwatch.app.domain.model.HealthCheckResult
import com.agentwatch.app.domain.repository.HealthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiState(
    val result: HealthCheckResult,
    val isScanning: Boolean = false,
    val elderMode: Boolean = false
)

class MainViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val repo: HealthRepository = HealthRepositoryImpl(application.applicationContext)

    private val _state = MutableStateFlow(UiState(result = repo.current()))
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        // 初始化時進行第一次健檢
        runHealthCheck()
    }

    fun runHealthCheck() {
        if (_state.value.isScanning) return
        viewModelScope.launch {
            _state.update { it.copy(isScanning = true) }
            val r = repo.runHealthCheck()
            _state.update { it.copy(result = r, isScanning = false) }
        }
    }

    fun setBlocked(packageName: String, blocked: Boolean) {
        viewModelScope.launch {
            val r = repo.setBlocked(packageName, blocked)
            _state.update { it.copy(result = r) }
        }
    }

    fun setElderMode(enabled: Boolean) = _state.update { it.copy(elderMode = enabled) }
}
