package com.geunho.jenaljettae.features.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geunho.jenaljettae.domain.model.AppThemeMode
import com.geunho.jenaljettae.domain.model.NotificationPermissionStatus
import com.geunho.jenaljettae.domain.repository.NotificationPermissionRepository
import com.geunho.jenaljettae.domain.repository.ThemeRepository
import com.geunho.jenaljettae.domain.repository.NotificationSettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// MARK: - Settings UI State | 설정 화면 표시 상태
data class SettingsUiState(
    val selectedTheme: AppThemeMode = AppThemeMode.SYSTEM,
    val notificationStatus: NotificationPermissionStatus? = null,
    val appVersion: String = "v-",
    val notificationsEnabled: Boolean? = null,
    val canScheduleNotifications: Boolean = false,
    val isUpdatingNotifications: Boolean = false,
    val showsNotificationPermissionAlert: Boolean = false,
    val notificationError: String? = null
) {
    val isNotificationOn: Boolean
        get() = notificationsEnabled == true && canScheduleNotifications

    val notificationStatusText: String
        get() = when {
            notificationsEnabled == null -> "확인 중"
            notificationsEnabled == false -> "해제됨"
            notificationStatus == NotificationPermissionStatus.AUTHORIZED && !canScheduleNotifications -> "허용 안 됨"
            else -> when (notificationStatus) {
            null -> "확인 중"
            NotificationPermissionStatus.AUTHORIZED -> "허용됨"
            NotificationPermissionStatus.DENIED -> "허용 안 됨"
            NotificationPermissionStatus.NOT_DETERMINED -> "미설정"
            NotificationPermissionStatus.UNKNOWN -> "확인 필요"
            }
        }
}

// MARK: - Settings ViewModel | 화면 테마 및 알림 권한 상태 관리
class SettingsViewModel(
    private val themeRepository: ThemeRepository,
    private val notificationPermissionRepository: NotificationPermissionRepository,
    appVersion: String,
    notificationSettingsRepository: NotificationSettingsRepository,
    private val canSchedule: () -> Boolean,
    private val updateNotifications: suspend (Boolean) -> Unit
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState(appVersion = appVersion))
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            notificationSettingsRepository.isEnabled
                .catch { error ->
                    _uiState.update { it.copy(notificationError = "알림 설정을 불러오지 못했어요. ${error.localizedMessage.orEmpty()}") }
                }
                .collect { enabled -> _uiState.update { it.copy(notificationsEnabled = enabled) } }
        }
        viewModelScope.launch {
            themeRepository.selectedTheme.collect { theme ->
                _uiState.update { it.copy(selectedTheme = theme) }
            }
        }
    }

    // MARK: - Select Theme | 변경된 테마 저장
    fun selectTheme(theme: AppThemeMode) {
        if (_uiState.value.selectedTheme == theme) return
        viewModelScope.launch { themeRepository.saveTheme(theme) }
    }

    // MARK: - Refresh Notification Status | 시스템 알림 허용 여부 갱신
    fun refreshNotificationStatus() {
        val status = notificationPermissionRepository.authorizationStatus()
        val allowed = canSchedule()
        _uiState.update { it.copy(notificationStatus = status, canScheduleNotifications = allowed) }
    }

    // MARK: - Notification Settings | 전체 알림 변경
    fun setNotificationsEnabled(enabled: Boolean) {
        if (_uiState.value.isUpdatingNotifications || _uiState.value.notificationsEnabled == null) return
        refreshNotificationStatus()
        if (enabled && !_uiState.value.canScheduleNotifications) {
            _uiState.update { it.copy(showsNotificationPermissionAlert = true) }
            return
        }
        _uiState.update { it.copy(isUpdatingNotifications = true, notificationError = null) }
        viewModelScope.launch {
            try {
                updateNotifications(enabled)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update { it.copy(notificationError = "알림 설정을 변경하지 못했어요. ${error.localizedMessage.orEmpty()}") }
            } finally {
                refreshNotificationStatus()
                _uiState.update { it.copy(isUpdatingNotifications = false) }
            }
        }
    }

    fun dismissNotificationPermissionAlert() {
        _uiState.update { it.copy(showsNotificationPermissionAlert = false) }
    }

    fun dismissNotificationError() {
        _uiState.update { it.copy(notificationError = null) }
    }
}
