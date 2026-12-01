package com.geunho.jenaljettae.domain.repository

import kotlinx.coroutines.flow.Flow

// MARK: - Notification Settings Repository | 전체 알림 설정
interface NotificationSettingsRepository {
    val isEnabled: Flow<Boolean>
    suspend fun setEnabled(enabled: Boolean)
}
