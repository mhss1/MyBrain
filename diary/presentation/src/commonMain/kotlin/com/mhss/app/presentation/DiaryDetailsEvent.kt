package com.mhss.app.presentation

import com.mhss.app.domain.model.Mood

sealed class DiaryDetailsEvent {
    data object DeleteEntry : DiaryDetailsEvent()
    data object ToggleReadingMode : DiaryDetailsEvent()
    data object ScreenOnStop : DiaryDetailsEvent()
    data class UpdateTitle(val title: String) : DiaryDetailsEvent()
    data class UpdateContent(val content: String) : DiaryDetailsEvent()
    data class UpdateMood(val mood: Mood) : DiaryDetailsEvent()
    data class UpdateDate(val date: Long) : DiaryDetailsEvent()
}
