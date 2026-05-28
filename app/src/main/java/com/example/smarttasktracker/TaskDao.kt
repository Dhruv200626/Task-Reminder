package com.example.smarttasktracker

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    // Button 1: "Get everything on the shelf."
    // It automatically updates the screen whenever a new task is added.
    @Query("SELECT * FROM tasks_table ORDER BY isCompleted ASC, id DESC")
    fun getAllTasks(): Flow<List<Task>>

    // Button 2: "Put a new task box onto the shelf."
    // If a task with the same barcode exists, it replaces it.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task)

    // Button 3: "Update a box" (e.g., when you check it off as completed).
    @Update
    suspend fun updateTask(task: Task)

    // Button 4: "Throw a box away."
    @Delete
    suspend fun deleteTask(task: Task)
}