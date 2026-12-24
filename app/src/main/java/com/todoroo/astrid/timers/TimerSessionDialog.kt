package com.todoroo.astrid.timers

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import org.tasks.R
import org.tasks.activities.DateAndTimePickerActivity
import org.tasks.activities.DateAndTimePickerActivity.Companion.EXTRA_TIMESTAMP
import org.tasks.calendars.AndroidCalendar
import org.tasks.ui.TaskEditViewModel
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalPermissionsApi::class)
@Composable
internal fun TimerSessionDialog(
    session: TaskEditViewModel.PendingSession,
    viewModel: TaskEditViewModel,
) {
    val context = LocalContext.current
    var start by rememberSaveable { mutableLongStateOf(session.time.start) }
    var end by rememberSaveable { mutableLongStateOf(session.time.end) }
    var editingStart by rememberSaveable { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data ?: return@rememberLauncherForActivityResult
            if (editingStart) start = data.getLongExtra(EXTRA_TIMESTAMP, start)
            else end = data.getLongExtra(EXTRA_TIMESTAMP, end)
        }
    }
    fun edit(isStart: Boolean) {
        editingStart = isStart
        picker.launch(
            Intent(context, DateAndTimePickerActivity::class.java)
                .putExtra(EXTRA_TIMESTAMP, if (isStart) start else end)
        )
    }

    val permissions = rememberMultiplePermissionsState(
        listOf(Manifest.permission.WRITE_CALENDAR, Manifest.permission.READ_CALENDAR)
    )
    var calendar by remember { mutableStateOf<AndroidCalendar?>(null) }
    var loading by remember { mutableStateOf(true) }
    var retry by remember { mutableIntStateOf(0) }
    LaunchedEffect(retry, permissions.allPermissionsGranted) {
        loading = true
        calendar = viewModel.sessionCalendar(session)
        loading = false
    }

    val format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM)
    AlertDialog(
        onDismissRequest = viewModel::skipSession,
        title = { Text(session.title, maxLines = 2) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                calendar?.let { Text(it.name) }
                if (!loading && calendar == null) {
                    Text(stringResource(R.string.timer_calendar_unavailable), color = MaterialTheme.colorScheme.error)
                }
                TextButton(enabled = !session.saving, onClick = { edit(true) }) {
                    Text(stringResource(R.string.timer_start_time, format.format(Date(start))))
                }
                TextButton(enabled = !session.saving, onClick = { edit(false) }) {
                    Text(stringResource(R.string.timer_end_time, format.format(Date(end))))
                }
                if (end > start) {
                    Text(stringResource(R.string.timer_duration, DateUtils.formatElapsedTime((end - start) / 1000)))
                } else {
                    Text(stringResource(R.string.timer_invalid_range), color = MaterialTheme.colorScheme.error)
                }
                if (session.failed) {
                    Text(stringResource(R.string.gcal_TEA_error), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !loading && !session.saving && end > start,
                onClick = {
                    val destination = calendar
                    when {
                        !permissions.allPermissionsGranted -> permissions.launchMultiplePermissionRequest()
                        destination == null -> retry++
                        else -> viewModel.recordSession(destination.id, TimerSession(start, end))
                    }
                },
            ) {
                val label = if (calendar == null || session.failed) {
                    R.string.timer_retry
                } else {
                    R.string.timer_add_to_calendar
                }
                Text(stringResource(label))
            }
        },
        dismissButton = {
            TextButton(enabled = !session.saving, onClick = viewModel::skipSession) {
                Text(stringResource(R.string.timer_skip))
            }
        },
    )
}
