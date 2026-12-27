package com.nerdflanders.simpletodo.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.repeatOnLifecycle
import com.nerdflanders.simpletodo.data.Reminder
import com.nerdflanders.simpletodo.data.groupReminders
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun ListScreen(
    state: ReminderListState,
    busyIds: Set<Long>,
    onComplete: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onRetry: () -> Unit,
) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                now = System.currentTimeMillis()
                delay(1_000)
            }
        }
    }
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val reminders = state.items
    if (state.error != null) {
        Column(Modifier.padding(20.dp)) {
            Text(state.error, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry) { Text("Retry") }
        }
    } else if (reminders == null) {
        CircularProgressIndicator(Modifier.padding(24.dp))
    } else if (reminders.isEmpty()) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("A little space to breathe.", style = MaterialTheme.typography.headlineSmall)
            Text("No reminders yet. Go back to add your first one.")
        }
    } else {
        val groups = groupReminders(reminders, now)
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            listOf(
                "Overdue" to groups.overdue,
                "Upcoming" to groups.upcoming,
                "Completed" to groups.completed,
            ).forEach { (title, items) ->
                if (items.isNotEmpty()) {
                    item(key = title) {
                        Text(
                            title,
                            modifier = Modifier.padding(top = 12.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (title == "Overdue") MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary,
                        )
                    }
                    items(items, key = { it.id }) { reminder ->
                        ReminderCard(
                            reminder,
                            overdue = !reminder.completed && reminder.dueAt < now,
                            busy = reminder.id in busyIds,
                            onComplete = { onComplete(reminder.id) },
                            onDelete = { deletingId = reminder.id },
                        )
                    }
                }
            }
            item { Text("", Modifier.padding(bottom = 8.dp)) }
        }
    }
    deletingId?.let { id ->
        AlertDialog(
            onDismissRequest = { deletingId = null },
            title = { Text("Delete reminder?") },
            text = { Text("This reminder will be permanently removed.") },
            confirmButton = {
                TextButton(onClick = { onDelete(id); deletingId = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deletingId = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ReminderCard(
    reminder: Reminder,
    overdue: Boolean,
    busy: Boolean,
    onComplete: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val local = Instant.ofEpochMilli(reminder.dueAt).atZone(ZoneId.systemDefault())
    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm a"
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (overdue) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(reminder.text, style = MaterialTheme.typography.bodyLarge)
            Text(
                local.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)) +
                    " at " + local.format(DateTimeFormatter.ofPattern(pattern)),
                style = MaterialTheme.typography.bodySmall,
            )
            Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                if (reminder.completed) {
                    Text("Completed", style = MaterialTheme.typography.labelMedium)
                } else {
                    IconButton(onClick = onComplete, enabled = !busy) {
                        Icon(Icons.Rounded.Check, "Complete ${reminder.text}")
                    }
                }
                IconButton(onClick = onDelete, enabled = !busy) {
                    Icon(Icons.Rounded.DeleteOutline, "Delete ${reminder.text}")
                }
            }
        }
    }
}
