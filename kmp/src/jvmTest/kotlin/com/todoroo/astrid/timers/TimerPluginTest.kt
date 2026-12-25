package com.todoroo.astrid.timers

import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.mockito.kotlin.mock
import org.tasks.data.entity.Task
import org.tasks.time.DateTimeUtils2

class TimerPluginTest {
    @After fun tearDown() = DateTimeUtils2.setCurrentMillisSystem()

    @Test fun stoppingReturnsOnlyTheLatestSessionAndCountsItOnce() = runTest {
        val timer = TimerPlugin(mock(), mock())
        val task = Task(elapsedSeconds = 42)

        DateTimeUtils2.setCurrentMillisFixed(10_000)
        timer.startTimer(task)
        DateTimeUtils2.setCurrentMillisFixed(22_345)
        timer.startTimer(task)

        assertEquals(TimerSession(10_000, 22_345), timer.stopTimer(task))
        assertEquals(0L, task.timerStart)
        assertEquals(54, task.elapsedSeconds)
        assertNull(timer.stopTimer(task))
        assertEquals(54, task.elapsedSeconds)
    }
}
