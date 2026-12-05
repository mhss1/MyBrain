package com.mhss.app.domain.model

data class UpsertTaskResult(
    val task: Task,
    val alarmSchedulingValid: Boolean
)
