package com.geunho.jenaljettae.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.geunho.jenaljettae.domain.repository.NotificationSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// MARK: - Notification Settings | 전체 알림 설정 저장
class DataStoreNotificationSettingsRepository(context: Context) : NotificationSettingsRepository {
    private val dataStore = context.applicationContext.settingsDataStore
    private val enabledKey = booleanPreferencesKey("notificationsEnabled")

    override val isEnabled: Flow<Boolean> = dataStore.data.map { it[enabledKey] ?: true }

    override suspend fun setEnabled(enabled: Boolean) {
        dataStore.edit { it[enabledKey] = enabled }
    }
}
