package com.streak5.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val sortOrder: Int,
    val createdAtEpochDay: Long,
    val isActive: Boolean = true
)
