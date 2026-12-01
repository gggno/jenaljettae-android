package com.geunho.jenaljettae.domain.usecase

import com.geunho.jenaljettae.domain.model.ItemReminder
import com.geunho.jenaljettae.domain.model.ManagedItem
import com.geunho.jenaljettae.domain.model.ManagedItemType
import com.geunho.jenaljettae.domain.model.PassDraft
import com.geunho.jenaljettae.domain.repository.CouponImageRepository
import com.geunho.jenaljettae.domain.repository.ManagedItemRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

// MARK: - Save Pass UseCase | 이용권 입력값 검증, 이미지·Room 저장
// 기존 CouponImageRepository를 재사용해 이미지 스키마 변경을 피함
class SavePassUseCase(
    private val repository: ManagedItemRepository,
    private val imageRepository: CouponImageRepository
) {
    // MARK: - Execute | 필수값 확인 후 Domain 모델 생성·저장
    suspend fun execute(draft: PassDraft, editingItem: ManagedItem? = null, reminder: ItemReminder? = editingItem?.reminder): ManagedItem {
        require(editingItem == null || editingItem.type == ManagedItemType.PASS)
        val title = draft.title.trim()

        require(title.isNotEmpty()) { "이용권 이름을 입력해주세요." }
        val startDate = requireNotNull(draft.startDate) { "시작일을 선택해주세요." }
        val endDate = requireNotNull(draft.endDate) { "종료일을 선택해주세요." }
        require(!endDate.isBefore(startDate)) { "종료일은 시작일보다 빠를 수 없어요." }

        // MARK: - Save Image | Photo Picker URI를 앱 내부 파일로 영구 저장
        val imageChange = prepareItemEditImage(draft.imageUri, editingItem, imageRepository)
        val savedImageFileName = imageChange.finalFileName

        // MARK: - Create Item | 기존 ManagedItem을 이용권 유형으로 재사용
        val item = ManagedItem(
            id = editingItem?.id ?: java.util.UUID.randomUUID().toString(),
            createdAt = editingItem?.createdAt ?: System.currentTimeMillis(),
            type = ManagedItemType.PASS,
            title = title,
            detail = draft.place.trim(),
            startDate = startDate,
            endDate = endDate,
            couponNumber = draft.passNumber.trim().ifEmpty { null },
            memo = draft.memo.trim().ifEmpty { null },
            imageFileName = savedImageFileName,
            reminder = reminder
        )

        // MARK: - Save Item | Room 실패 시 새 이미지 파일도 제거
        try {
            require(reminder == null || ReminderDatesUseCase.next(item) != null) { "알림 시간을 미래로 설정해 주세요." }
            repository.saveItem(item)
        } catch (error: Exception) {
            if (imageChange.newlyCreatedFileName != null) {
                withContext(NonCancellable) {
                    try {
                        imageRepository.deleteImage(imageChange.newlyCreatedFileName)
                    } catch (cleanupError: Exception) {
                        if (cleanupError is CancellationException) throw cleanupError
                        error.addSuppressed(cleanupError)
                    }
                }
            }
            throw error
        }

        imageChange.cleanupReplaced(imageRepository)
        return item
    }
}
