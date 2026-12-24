package com.todoroo.astrid.timers

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.mockito.kotlin.mock
import org.tasks.data.entity.Task
import org.tasks.time.DateTimeUtils2.currentTimeMillis

class TimerPluginTest {
    @Test fun stoppingReturnsOnlyTheLatestSessionAndCountsItOnce() = runTest {
        val timer = TimerPlugin(mock(), mock())
        val start = currentTimeMillis() - 12_345
        val task = Task(timerStart = start, elapsedSeconds = 42)

        val session = requireNotNull(timer.stopTimer(task))
        assertEquals(start, session.start)
        assertEquals(0L, task.timerStart)
        assertNull(timer.stopTimer(task))
        assertEquals(42 + ((session.end - start) / 1000).toInt(), task.elapsedSeconds)
    }
}
