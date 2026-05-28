package com.example.smarttasktracker

import androidx.room.Entity
import androidx.room.PrimaryKey

// 1. This tells the phone: "Hey, make a storage shelf specifically for Tasks!"
@Entity(tableName = "tasks_table")
data class Task(
    // 2. A unique ID number for every task (like a barcode) so the phone doesn't get them mixed up.
    // "autoGenerate = true" means the phone automatically numbers them: 1, 2, 3...
    @PrimaryKey(autoGenerate = true) val id: Int = 0,

    // 3. The actual text details of the task
    val title: String,
    val description: String = "",

    // 4. Is the task done? (True or False). It starts as False (not done).
    val isCompleted: Boolean = false,

    // 5. A category tag so we can sort them later (like "Work", "Health", "Personal")
    val category: String = "General",

    // 6. A counter to see how many days in a row you've completed this habit!
    val streak: Int = 0,

    // 7. Time for the reminder alarm in milliseconds (Long)
    val reminderTime: Long? = null
)
