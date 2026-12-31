package com.sa4ac3n.umr.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sa4ac3n.umr.R
import com.sa4ac3n.umr.packing.MAX_QUANTITY
import com.sa4ac3n.umr.packing.PackingCategory
import com.sa4ac3n.umr.packing.PackingItem
import com.sa4ac3n.umr.packing.PackingProfile
import com.sa4ac3n.umr.packing.PackingStatus
import com.sa4ac3n.umr.packing.PackingStore
import com.sa4ac3n.umr.packing.filterPackingByProfile
import com.sa4ac3n.umr.packing.packingProgress
import java.util.UUID
import kotlinx.coroutines.launch

@StringRes
private fun PackingStatus.label(): Int = when (this) {
    PackingStatus.NEEDED -> R.string.status_needed
    PackingStatus.BOUGHT -> R.string.status_bought
    PackingStatus.PACKED -> R.string.status_packed
    PackingStatus.NOT_NEEDED -> R.string.status_not_needed
}

@Composable
fun PackingScreen(contentPadding: PaddingValues) {
    val context = LocalContext.current
    val store = remember { PackingStore(context) }
    val saved by store.items.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var adding by rememberSaveable { mutableStateOf(false) }
    var selectedProfile by rememberSaveable { mutableStateOf(PackingProfile.ALL) }
    val allItems = saved ?: return
    val visibleItems = remember(allItems, selectedProfile) {
        filterPackingByProfile(allItems, selectedProfile)
    }
    val (packed, wanted) = packingProgress(visibleItems)
    val remaining = (wanted - packed).coerceAtLeast(0)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.packing_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PackingProfile.entries.forEach { profile ->
                        FilterChip(
                            selected = selectedProfile == profile,
                            onClick = { selectedProfile = profile },
                            label = { Text(stringResource(profile.label)) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.packing_progress, packed, wanted))
                    Text(
                        text = stringResource(R.string.packing_remaining, remaining),
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                LinearProgressIndicator(
                    progress = { if (wanted == 0) 0f else packed / wanted.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Text(
                        text = stringResource(R.string.packing_ihram_reminder),
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Button(onClick = { adding = true }) { Text(stringResource(R.string.add_item)) }
            }
        }
        PackingCategory.entries.forEach { category ->
            val inCategory = visibleItems.filter { it.category == category }
            if (inCategory.isNotEmpty()) {
                item(key = "header_" + category.name) {
                    Text(
                        text = stringResource(category.label),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(inCategory, key = { it.id }) { item ->
                    PackingRow(
                        item = item,
                        onChange = { scope.launch { store.save(it) } },
                        onDelete = { scope.launch { store.delete(item) } }
                    )
                }
            }
        }
    }

    if (adding) {
        AddItemDialog(
            onDismiss = { adding = false },
            onAdd = { name, category ->
                adding = false
                // The time prefix keeps the user's items in the order they were added.
                val id = "custom_" + System.currentTimeMillis() + "_" + UUID.randomUUID()
                scope.launch { store.save(PackingItem(id, category, customName = name)) }
            }
        )
    }
}

@Composable
private fun PackingRow(item: PackingItem, onChange: (PackingItem) -> Unit, onDelete: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    val name = item.customName ?: item.nameRes?.let { stringResource(it) }.orEmpty()

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(text = name, style = MaterialTheme.typography.bodyLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    TextButton(onClick = { menuOpen = true }) {
                        Text(stringResource(item.status.label()))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        PackingStatus.entries.forEach { status ->
                            DropdownMenuItem(
                                text = { Text(stringResource(status.label())) },
                                onClick = {
                                    menuOpen = false
                                    onChange(item.copy(status = status))
                                }
                            )
                        }
                    }
                }
                TextButton(
                    onClick = { onChange(item.copy(quantity = item.quantity - 1)) },
                    enabled = item.quantity > 1
                ) { Text("−") }
                Text(item.quantity.toString())
                TextButton(
                    onClick = { onChange(item.copy(quantity = item.quantity + 1)) },
                    enabled = item.quantity < MAX_QUANTITY
                ) { Text("+") }
                if (item.isCustom) {
                    TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) }
                }
            }
        }
    }
}

@Composable
private fun AddItemDialog(onDismiss: () -> Unit, onAdd: (String, PackingCategory) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(PackingCategory.CLOTHING) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_item)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text(stringResource(R.string.item_name)) },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PackingCategory.entries.forEach {
                        FilterChip(
                            selected = category == it,
                            onClick = { category = it },
                            label = { Text(stringResource(it.label)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(name.trim(), category) },
                enabled = name.isNotBlank()
            ) { Text(stringResource(R.string.add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
