package com.streak5.app.domain

import java.time.LocalDate

data class TaskSnapshot(
    val id: Long,
    val title: String,
    val sortOrder: Int,
    val createdAt: LocalDate,
    val isActive: Boolean,
    val completedDays: Set<LocalDate>
) {
    fun isCompletedOn(date: LocalDate): Boolean = date in completedDays
}
