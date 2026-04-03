package com.codsoft.todoapp.data

data class Task(
    val id: Int = 0,
    val title: String,
    val description: String = "",
    val priority: String = "Medium",
    val dueDate: String = "",
    val dueTime: String = "",
    val timeOfDay: String = "",
    val isCompleted: Boolean = false,
    val isOverdue: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)