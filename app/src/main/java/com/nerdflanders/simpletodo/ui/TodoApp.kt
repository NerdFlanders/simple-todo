package com.nerdflanders.simpletodo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoApp(viewModel: ReminderViewModel, onEnableAlerts: () -> Unit) {
    val text by viewModel.text.collectAsStateWithLifecycle()
    val date by viewModel.date.collectAsStateWithLifecycle()
    val minute by viewModel.minute.collectAsStateWithLifecycle()
    val list by viewModel.showingList.collectAsStateWithLifecycle()
    val saving by viewModel.saving.collectAsStateWithLifecycle()
    val listState by viewModel.listState.collectAsStateWithLifecycle()
    val busyIds by viewModel.busyIds.collectAsStateWithLifecycle()
    val capability by viewModel.capability.collectAsStateWithLifecycle()
    val focusRequest by viewModel.focusRequest.collectAsStateWithLifecycle()
    val permissionPrompt by viewModel.permissionPrompt.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { snackbar.showSnackbar(it) }
    }
    BackHandler(enabled = list) { viewModel.showList(false) }
    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(if (list) "Reminders" else "Simple Todo") },
                navigationIcon = {
                    if (list) {
                        IconButton(onClick = { viewModel.showList(false) }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Add a reminder")
                        }
                    }
                },
                actions = {
                    if (!list) {
                        IconButton(onClick = { viewModel.showList(true) }) {
                            Icon(Icons.AutoMirrored.Rounded.List, "Show reminders")
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            capability.warning?.let { warning ->
                Card(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(warning, style = MaterialTheme.typography.bodySmall)
                        Row {
                            TextButton(onClick = onEnableAlerts) { Text("Enable alerts") }
                        }
                    }
                }
            }
            if (list) {
                ListScreen(listState, busyIds, viewModel::complete, viewModel::delete, viewModel::loadList)
            } else {
                EntryScreen(
                    text, LocalDate.ofEpochDay(date), LocalTime.of(minute / 60, minute % 60),
                    saving, focusRequest, viewModel::setText, viewModel::setDate, viewModel::setTime,
                    viewModel::add,
                )
            }
        }
    }
    if (permissionPrompt) {
        AlertDialog(
            onDismissRequest = viewModel::dismissPermissionPrompt,
            title = { Text("Enable reminder alerts?") },
            text = { Text("Your reminder is saved. Allow notifications and exact alarms to receive on-time alerts.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.dismissPermissionPrompt()
                    onEnableAlerts()
                }) { Text("Enable") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissPermissionPrompt) { Text("Not now") }
            },
        )
    }
}
