package com.example.smarttasktracker

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val taskDao = TaskDatabase.getDatabase(application).taskDao()
    val allTasks: Flow<List<Task>> = taskDao.getAllTasks()

    fun addTask(title: String, description: String, category: String, reminderTime: Long? = null) {
        viewModelScope.launch {
            val newTask = Task(
                title = title, 
                description = description, 
                category = category,
                reminderTime = reminderTime
            )
            taskDao.insertTask(newTask)
            
            reminderTime?.let {
                scheduleAlarm(title, it)
            }
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            taskDao.updateTask(task)
            
            // If reminder time changed or is new, reschedule
            task.reminderTime?.let {
                scheduleAlarm(task.title, it)
            }
        }
    }

    private fun scheduleAlarm(taskTitle: String, timeMillis: Long) {
        val intent = Intent(getApplication(), ReminderReceiver::class.java).apply {
            putExtra("TASK_TITLE", taskTitle)
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            getApplication(),
            timeMillis.toInt(), // Unique request code
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val alarmManager = getApplication<Application>().getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                timeMillis,
                pendingIntent
            )
        } catch (e: SecurityException) {
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                timeMillis,
                pendingIntent
            )
        }
    }

    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            val updatedTask = task.copy(isCompleted = !task.isCompleted)
            taskDao.updateTask(updatedTask)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            taskDao.deleteTask(task)
        }
    }
}
