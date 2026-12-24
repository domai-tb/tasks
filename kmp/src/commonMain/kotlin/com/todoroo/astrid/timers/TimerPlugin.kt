/*
 * Copyright (c) 2012 Todoroo Inc
 *
 * See the file "LICENSE" for the full license governing this code.
 */
package com.todoroo.astrid.timers

import jakarta.inject.Inject
import org.tasks.data.dao.TaskDao
import org.tasks.data.entity.Task
import org.tasks.notifications.Notifier
import org.tasks.time.DateTimeUtils2.currentTimeMillis

data class TimerSession(val start: Long, val end: Long)

class TimerPlugin @Inject constructor(
    private val notifier: Notifier,
    private val taskDao: TaskDao,
) {
    suspend fun startTimer(task: Task) {
        if (task.timerStart == 0L) {
            task.timerStart = currentTimeMillis()
        }
        save(task)
    }

    suspend fun stopTimer(task: Task): TimerSession? {
        val session = if (task.timerStart > 0) {
            val start = task.timerStart
            val end = currentTimeMillis()
            task.timerStart = 0L
            task.elapsedSeconds += ((end - start) / 1000L).toInt()
            TimerSession(start, end)
        } else {
            null
        }
        save(task)
        return session
    }

    private suspend fun save(task: Task) {
        taskDao.update(task)
        notifier.updateTimerNotification()
    }
}
