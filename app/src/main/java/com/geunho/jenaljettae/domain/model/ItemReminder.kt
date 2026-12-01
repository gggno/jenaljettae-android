package com.geunho.jenaljettae.domain.model

// MARK: - Item Reminder | 기준일보다 며칠 전인지와 하루 중 시각 저장
data class ItemReminder(val daysBefore: Int, val timeMinutes: Int) {
    init {
        require(daysBefore in 0..30)
        require(timeMinutes in 0..1439)
    }
}
