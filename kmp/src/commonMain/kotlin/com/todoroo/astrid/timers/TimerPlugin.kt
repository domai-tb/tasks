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
        updateTimer(task, true)
    }

    suspend fun stopTimer(task: Task): TimerSession? {
        return updateTimer(task, false)
    }

    private suspend fun updateTimer(task: Task, start: Boolean): TimerSession? {
        var session: TimerSession? = null
        if (start) {
            if (task.timerStart == 0L) {
                task.timerStart = currentTimeMillis()
            }
        } else {
            if (task.timerStart > 0) {
                session = TimerSession(task.timerStart, currentTimeMillis())
                val newElapsed = ((session.end - session.start) / 1000L).toInt()
                task.timerStart = 0L
                task.elapsedSeconds += newElapsed
            }
        }
        taskDao.update(task)
        notifier.updateTimerNotification()
        return session
    }
}
