package com.sa4ac3n.umr.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sa4ac3n.umr.R
import com.sa4ac3n.umr.counter.CounterStore
import com.sa4ac3n.umr.counter.CounterType
import com.sa4ac3n.umr.counter.SaiDirection
import com.sa4ac3n.umr.counter.TOTAL_LAPS
import kotlinx.coroutines.launch

@Composable
fun RitualsScreen(contentPadding: PaddingValues) {
    val context = LocalContext.current
    val store = remember { CounterStore(context) }
    val snapshot by store.snapshot.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    var type by rememberSaveable { mutableStateOf(CounterType.TAWAF) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var showGuide by rememberSaveable { mutableStateOf(true) }

    // Keep the screen awake while the counter is open.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = showGuide,
                onClick = { showGuide = true },
                label = { Text(stringResource(R.string.guide_title)) }
            )
            FilterChip(
                selected = !showGuide,
                onClick = { showGuide = false },
                label = { Text(stringResource(R.string.counters_tab)) }
            )
        }
        if (showGuide) {
            UmrahGuide()
            return@Column
        }
        Text(
            text = stringResource(R.string.counters_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CounterType.entries.forEach {
                FilterChip(
                    selected = type == it,
                    onClick = { type = it },
                    label = {
                        Text(stringResource(if (it == CounterType.TAWAF) R.string.tawaf else R.string.sai))
                    }
                )
            }
        }

        // Nothing is tappable until the saved count has been read.
        val data = snapshot ?: return@Column
        val counter = data.of(type)

        Text(
            text = stringResource(R.string.laps_of, counter.completed, TOTAL_LAPS),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold
        )
        LinearProgressIndicator(
            progress = { counter.completed / TOTAL_LAPS.toFloat() },
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = if (counter.isComplete) {
                stringResource(R.string.laps_done)
            } else {
                stringResource(R.string.laps_remaining, counter.remaining)
            },
            style = MaterialTheme.typography.titleMedium
        )
        if (type == CounterType.SAI) {
            counter.saiDirection()?.let {
                Text(
                    text = stringResource(
                        if (it == SaiDirection.SAFA_TO_MARWA) R.string.safa_to_marwa else R.string.marwa_to_safa
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Button(
            onClick = {
                if (data.vibrate) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                scope.launch { store.record(type) }
            },
            enabled = !counter.isComplete,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            Text(
                text = stringResource(R.string.record_lap),
                style = MaterialTheme.typography.headlineMedium
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { scope.launch { store.undo(type) } },
                enabled = counter.completed > 0
            ) { Text(stringResource(R.string.undo)) }
            OutlinedButton(
                onClick = { confirmReset = true },
                enabled = counter.completed > 0
            ) { Text(stringResource(R.string.reset)) }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(R.string.vibrate))
            Switch(
                checked = data.vibrate,
                onCheckedChange = { scope.launch { store.setVibrate(it) } }
            )
        }
        Text(
            text = stringResource(if (type == CounterType.TAWAF) R.string.tawaf_note else R.string.sai_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.reset_title)) },
            text = { Text(stringResource(R.string.reset_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    scope.launch { store.reset(type) }
                }) { Text(stringResource(R.string.reset)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}
