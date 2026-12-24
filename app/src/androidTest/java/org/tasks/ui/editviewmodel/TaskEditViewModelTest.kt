package org.tasks.ui.editviewmodel

import com.todoroo.astrid.timers.TimerSession
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.tasks.data.entity.Task
import org.tasks.makers.TaskMaker.newTask

@HiltAndroidTest
class TaskEditViewModelTest : BaseTaskEditViewModelTest() {
    @Test
    fun onlyOfferSessionsForAnEnabledCalendar() = runBlocking {
        setup(Task(title = "Work", notes = "Notes", elapsedSeconds = 120))
        val time = TimerSession(10_000, 30_000)
        viewModel.eventUri.value = null
        for (disabled in listOf(null, "", "0", "-1")) {
            viewModel.setCalendar(disabled)
            viewModel.offerSession(time)
            assertNull(viewModel.session.value)
        }

        viewModel.setCalendar("42")
        viewModel.offerSession(time)
        val session = requireNotNull(viewModel.session.value)
        assertEquals("42", session.calendarId)
        assertEquals("Work", session.title)
        assertEquals("Notes", session.notes)
        viewModel.recordSession("42", TimerSession(time.end, time.start))
        assertEquals(session, viewModel.session.value)
        viewModel.skipSession()
        assertNull(viewModel.session.value)
        assertEquals(120, viewModel.elapsedSeconds.value)
    }

    @Test
    fun clearingTheScheduledEventDisablesSessionRecording() = runBlocking {
        val uri = "content://com.android.calendar/events/1"
        setup(Task(title = "Work", calendarURI = uri))
        viewModel.setCalendar(null)
        val time = TimerSession(10_000, 30_000)
        viewModel.offerSession(time)
        assertEquals(uri, viewModel.session.value?.eventUri)
        viewModel.skipSession()
        viewModel.eventUri.value = null
        viewModel.offerSession(time)
        assertNull(viewModel.session.value)
    }

    @Test
    fun noChangesForNewTask() {
        setup(newTask())

        assertFalse(viewModel.hasChanges())
    }

    @Test
    fun dontSaveTaskWithoutChanges() = runBlocking {
        setup(newTask())

        assertFalse(save())

        assertTrue(taskDao.getAll().isEmpty())
    }

    @Test
    fun dontSaveTaskTwice() = runBlocking {
        setup(newTask())

        viewModel.setPriority(Task.Priority.HIGH)

        assertTrue(save())

        assertFalse(viewModel.save())
    }
}