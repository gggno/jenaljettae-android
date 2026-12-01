package com.geunho.jenaljettae.features.home.detail

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.geunho.jenaljettae.data.local.AppDatabase
import com.geunho.jenaljettae.data.repository.RoomManagedItemRepository
import com.geunho.jenaljettae.domain.model.ManagedItem
import com.geunho.jenaljettae.domain.model.ManagedItemType
import com.geunho.jenaljettae.ui.components.AppNavigationHeader
import com.geunho.jenaljettae.ui.theme.AppIcon
import com.geunho.jenaljettae.ui.theme.AppRadius
import com.geunho.jenaljettae.ui.theme.AppSpacing
import com.geunho.jenaljettae.ui.theme.AppTheme
import com.geunho.jenaljettae.ui.theme.AppTypography
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

// MARK: - Reminder Items | 통합 알림에 포함된 항목을 조회해 상세 이동
@Composable
fun ReminderItemListScreen(itemIds: List<String>, onBack: () -> Unit, onOpenDetail: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    val flow = remember(context) {
        RoomManagedItemRepository(AppDatabase.getInstance(context).managedItemDao()).observeItems()
            .map { Result.success(it) }
            .catch { emit(Result.failure(it)) }
    }
    val result by flow.collectAsStateWithLifecycle(initialValue = null)
    val ids = itemIds.distinct()
    val itemsById = result?.getOrNull()?.associateBy { it.id }.orEmpty()
    val visibleItems = ids.mapNotNull(itemsById::get)
    val colors = AppTheme.colors

    BackHandler(onBack = onBack)
    Column(modifier = modifier.fillMaxSize().background(colors.background)) {
        AppNavigationHeader(title = "알림 항목", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(AppSpacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
        ) {
            when {
                result == null -> item {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.primaryForeground)
                    }
                }
                result?.isFailure == true -> item {
                    ReminderListMessage(AppIcon.warning, "알림 항목을 불러올 수 없어요", "잠시 후 다시 확인해 주세요.")
                }
                visibleItems.isEmpty() -> item {
                    ReminderListMessage(AppIcon.bellOff, "확인할 항목이 없어요", "이미 삭제된 항목일 수 있어요.")
                }
                else -> {
                    item {
                        Text("확인할 항목을 선택해 주세요.", style = AppTypography.caption, color = colors.textSecondary)
                    }
                    items(visibleItems, key = { it.id }) { item ->
                        ReminderItemCard(item = item, onClick = { onOpenDetail(item.id) })
                    }
                    if (visibleItems.size < ids.size) {
                        item {
                            Text("일부 항목은 이미 삭제되었어요.", style = AppTypography.caption, color = colors.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

// MARK: - Reminder Card | 유형 아이콘, 항목 이름, 이동 화살표 표시
@Composable
private fun ReminderItemCard(item: ManagedItem, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val (icon, label) = when (item.type) {
        ManagedItemType.COUPON -> AppIcon.coupon to "쿠폰"
        ManagedItemType.PASS -> AppIcon.pass to "이용권"
        ManagedItemType.SUBSCRIPTION -> AppIcon.subscription to "정기 구독"
        ManagedItemType.SCHEDULE -> AppIcon.schedule to "일정"
    }

    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(AppRadius.card))
            .background(colors.inputSurface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(AppSpacing.medium),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp), tint = colors.primaryForeground)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)) {
            Text(item.title, style = AppTypography.itemTitle, color = colors.textPrimary)
            Text(label, style = AppTypography.caption, color = colors.textSecondary)
        }
        Icon(painterResource(AppIcon.chevronRight), contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.textSecondary)
    }
}

// MARK: - Reminder List Message | 조회 실패 또는 삭제된 항목 안내
@Composable
private fun ReminderListMessage(icon: Int, title: String, description: String) {
    val colors = AppTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = AppSpacing.xLarge),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(32.dp), tint = colors.textSecondary)
        Text(title, style = AppTypography.sectionTitle, color = colors.textPrimary, textAlign = TextAlign.Center)
        Text(description, style = AppTypography.caption, color = colors.textSecondary, textAlign = TextAlign.Center)
    }
}
