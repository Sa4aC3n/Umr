package com.sa4ac3n.umr.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.sa4ac3n.umr.trip.ArrivalOrder
import com.sa4ac3n.umr.trip.FlightSegmentEntity
import com.sa4ac3n.umr.trip.StayEntity
import com.sa4ac3n.umr.trip.TimelineEvent
import com.sa4ac3n.umr.trip.TimelineEventKind
import com.sa4ac3n.umr.trip.TransferEntity
import com.sa4ac3n.umr.trip.TransportMode
import com.sa4ac3n.umr.trip.TripCity
import com.sa4ac3n.umr.trip.TripPdfExporter
import com.sa4ac3n.umr.trip.TripRepository
import com.sa4ac3n.umr.trip.TripType
import com.sa4ac3n.umr.trip.TripWithDetails
import com.sa4ac3n.umr.trip.buildTripTimeline
import com.sa4ac3n.umr.trip.formatTimestamp
import com.sa4ac3n.umr.trip.parseDateTimeInput
import kotlinx.coroutines.launch

private enum class TripSubTab(@StringRes val label: Int) {
    TIMELINE(R.string.trip_tab_timeline),
    FLIGHTS(R.string.trip_tab_flights),
    STAYS(R.string.trip_tab_stays),
    TRANSFERS(R.string.trip_tab_transfers),
    PACKING(R.string.packing_title)
}

@StringRes
fun TripType.labelRes(): Int = when (this) {
    TripType.UMRAH -> R.string.trip_type_umrah
    TripType.HAJJ -> R.string.trip_type_hajj
    TripType.ZIYARAH -> R.string.trip_type_ziyarah
    TripType.COMBINED -> R.string.trip_type_combined
}

@StringRes
fun ArrivalOrder.labelRes(): Int = when (this) {
    ArrivalOrder.MAKKAH_FIRST -> R.string.arrival_makkah_first
    ArrivalOrder.MADINAH_FIRST -> R.string.arrival_madinah_first
}

@StringRes
fun TripCity.labelRes(): Int = when (this) {
    TripCity.MAKKAH -> R.string.channel_makkah
    TripCity.MADINAH -> R.string.channel_madinah
    TripCity.OTHER -> R.string.trip_city_other
}

@StringRes
fun TransportMode.labelRes(): Int = when (this) {
    TransportMode.HARAMAIN_TRAIN -> R.string.transport_train
    TransportMode.BUS -> R.string.transport_bus
    TransportMode.CAR -> R.string.transport_car
    TransportMode.OTHER -> R.string.transport_other
}

@StringRes
fun TimelineEventKind.labelRes(): Int = when (this) {
    TimelineEventKind.FLIGHT -> R.string.timeline_flight
    TimelineEventKind.STAY_CHECK_IN -> R.string.timeline_check_in
    TimelineEventKind.TRANSFER -> R.string.timeline_transfer
    TimelineEventKind.STAY_CHECK_OUT -> R.string.timeline_check_out
}

@Composable
fun TripsScreen(
    contentPadding: PaddingValues,
    initialOpenPacking: Boolean = false
) {
    val context = LocalContext.current
    val repository = remember { TripRepository(context) }
    val allTrips by repository.trips.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var selectedTripId by rememberSaveable { mutableStateOf<String?>(null) }
    var showArchived by rememberSaveable { mutableStateOf(false) }
    var activeTab by rememberSaveable {
        mutableStateOf(if (initialOpenPacking) TripSubTab.PACKING else TripSubTab.TIMELINE)
    }
    var showNewTripDialog by rememberSaveable { mutableStateOf(false) }
    var showAddFlightDialog by rememberSaveable { mutableStateOf(false) }
    var showAddStayDialog by rememberSaveable { mutableStateOf(false) }
    var showAddTransferDialog by rememberSaveable { mutableStateOf(false) }
    var tripToDelete by rememberSaveable { mutableStateOf<String?>(null) }
    var exportStatus by remember { mutableStateOf<String?>(null) }

    val visibleTrips = remember(allTrips, showArchived) {
        if (showArchived) allTrips else allTrips.filter { !it.trip.isArchived }
    }
    val selectedTrip: TripWithDetails? = remember(visibleTrips, selectedTripId) {
        visibleTrips.firstOrNull { it.trip.id == selectedTripId }
            ?: visibleTrips.firstOrNull { it.trip.isActive }
            ?: visibleTrips.firstOrNull()
    }

    if (activeTab == TripSubTab.PACKING) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
        ) {
            TripTabBar(
                activeTab = activeTab,
                onSelect = { activeTab = it },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
            PackingScreen(contentPadding = PaddingValues(0.dp))
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.trip_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.trip_offline_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = { showNewTripDialog = true }) {
                    Text(stringResource(R.string.trip_new))
                }
            }
        }

        item {
            TripTabBar(activeTab = activeTab, onSelect = { activeTab = it })
        }

        if (allTrips.any { it.trip.isArchived }) {
            item {
                FilterChip(
                    selected = showArchived,
                    onClick = { showArchived = !showArchived },
                    label = {
                        Text(
                            stringResource(
                                if (showArchived) R.string.trip_hide_archived else R.string.trip_show_archived
                            )
                        )
                    }
                )
            }
        }

        if (visibleTrips.size > 1) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    visibleTrips.forEach { item ->
                        FilterChip(
                            selected = selectedTrip?.trip?.id == item.trip.id,
                            onClick = { selectedTripId = item.trip.id },
                            label = {
                                val badge = when {
                                    item.trip.isArchived -> " (${stringResource(R.string.trip_archived_badge)})"
                                    item.trip.isActive -> " •"
                                    else -> ""
                                }
                                Text(item.trip.title + badge)
                            }
                        )
                    }
                }
            }
        }

        if (selectedTrip == null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.trip_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.trip_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = { showNewTripDialog = true }) {
                            Text(stringResource(R.string.trip_new))
                        }
                    }
                }
            }
        } else {
            item {
                TripSummaryCard(
                    details = selectedTrip,
                    exportStatus = exportStatus,
                    onSetActive = {
                        scope.launch { repository.setActiveTrip(selectedTrip.trip.id) }
                    },
                    onToggleArchive = {
                        scope.launch {
                            repository.setArchived(selectedTrip.trip.id, !selectedTrip.trip.isArchived)
                        }
                    },
                    onDelete = { tripToDelete = selectedTrip.trip.id },
                    onExportPdf = {
                        val result = TripPdfExporter.exportAndShare(context, selectedTrip)
                        exportStatus = if (result.isSuccess) {
                            context.getString(R.string.trip_export_ready)
                        } else {
                            context.getString(R.string.trip_export_failed)
                        }
                    }
                )
            }

            when (activeTab) {
                TripSubTab.TIMELINE -> {
                    val timeline = buildTripTimeline(selectedTrip)
                    if (timeline.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.trip_timeline_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(timeline, key = { it.id }) { event ->
                            TimelineCard(event)
                        }
                    }
                }

                TripSubTab.FLIGHTS -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { showAddFlightDialog = true }) {
                                Text(stringResource(R.string.flight_add))
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Text(
                                    text = stringResource(R.string.flight_miqat_disclaimer),
                                    modifier = Modifier.padding(14.dp),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    if (selectedTrip.flights.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.flight_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(selectedTrip.flights, key = { it.id }) { flight ->
                            FlightCard(
                                flight = flight,
                                onDelete = { scope.launch { repository.deleteFlight(flight.id) } }
                            )
                        }
                    }
                }

                TripSubTab.STAYS -> {
                    item {
                        Button(onClick = { showAddStayDialog = true }) {
                            Text(stringResource(R.string.stay_add))
                        }
                    }
                    if (selectedTrip.stays.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.stay_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(selectedTrip.stays, key = { it.id }) { stay ->
                            StayCard(
                                stay = stay,
                                onDelete = { scope.launch { repository.deleteStay(stay.id) } }
                            )
                        }
                    }
                }

                TripSubTab.TRANSFERS -> {
                    item {
                        Button(onClick = { showAddTransferDialog = true }) {
                            Text(stringResource(R.string.transfer_add))
                        }
                    }
                    if (selectedTrip.transfers.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.transfer_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(selectedTrip.transfers, key = { it.id }) { transfer ->
                            TransferCard(
                                transfer = transfer,
                                onDelete = { scope.launch { repository.deleteTransfer(transfer.id) } }
                            )
                        }
                    }
                }

                TripSubTab.PACKING -> Unit
            }
        }
    }

    if (showNewTripDialog) {
        NewTripDialog(
            onDismiss = { showNewTripDialog = false },
            onCreate = { title, type, order, start, end ->
                showNewTripDialog = false
                scope.launch {
                    val createdId = repository.createTrip(title, type, order, start, end)
                    selectedTripId = createdId
                }
            }
        )
    }

    if (showAddFlightDialog && selectedTrip != null) {
        AddFlightDialog(
            onDismiss = { showAddFlightDialog = false },
            onAdd = { airline, number, dep, arr, depMillis, arrMillis ->
                showAddFlightDialog = false
                scope.launch {
                    repository.addFlight(
                        tripId = selectedTrip.trip.id,
                        airline = airline,
                        flightNumber = number,
                        departureAirport = dep,
                        arrivalAirport = arr,
                        departureAtMillis = depMillis,
                        arrivalAtMillis = arrMillis
                    )
                }
            }
        )
    }

    if (showAddStayDialog && selectedTrip != null) {
        AddStayDialog(
            onDismiss = { showAddStayDialog = false },
            onAdd = { city, name, address, checkIn, checkOut ->
                showAddStayDialog = false
                scope.launch {
                    repository.addStay(
                        tripId = selectedTrip.trip.id,
                        city = city,
                        propertyName = name,
                        address = address,
                        checkInMillis = checkIn,
                        checkOutMillis = checkOut
                    )
                }
            }
        )
    }

    if (showAddTransferDialog && selectedTrip != null) {
        AddTransferDialog(
            onDismiss = { showAddTransferDialog = false },
            onAdd = { mode, from, to, depMillis ->
                showAddTransferDialog = false
                scope.launch {
                    repository.addTransfer(
                        tripId = selectedTrip.trip.id,
                        mode = mode,
                        fromLocation = from,
                        toLocation = to,
                        departureAtMillis = depMillis,
                        arrivalAtMillis = null
                    )
                }
            }
        )
    }

    tripToDelete?.let { idToDelete ->
        AlertDialog(
            onDismissRequest = { tripToDelete = null },
            title = { Text(stringResource(R.string.trip_delete_title)) },
            text = { Text(stringResource(R.string.trip_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    tripToDelete = null
                    scope.launch { repository.deleteTrip(idToDelete) }
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { tripToDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun TripTabBar(
    activeTab: TripSubTab,
    onSelect: (TripSubTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TripSubTab.entries.forEach { tab ->
            FilterChip(
                selected = activeTab == tab,
                onClick = { onSelect(tab) },
                label = { Text(stringResource(tab.label)) }
            )
        }
    }
}

@Composable
private fun TripSummaryCard(
    details: TripWithDetails,
    exportStatus: String?,
    onSetActive: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit,
    onExportPdf: () -> Unit
) {
    val trip = details.trip
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = trip.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                if (trip.isActive && !trip.isArchived) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.trip_active_badge),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            Text(
                text = "${stringResource(trip.tripType.labelRes())} • ${stringResource(trip.arrivalOrder.labelRes())}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val dateRange = listOfNotNull(trip.startDate, trip.endDate).joinToString(" → ")
            if (dateRange.isNotBlank()) {
                Text(text = dateRange, style = MaterialTheme.typography.bodySmall)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onExportPdf) {
                    Text(stringResource(R.string.trip_export_pdf))
                }
                if (!trip.isActive && !trip.isArchived) {
                    OutlinedButton(onClick = onSetActive) {
                        Text(stringResource(R.string.trip_set_active))
                    }
                }
                TextButton(onClick = onToggleArchive) {
                    Text(
                        stringResource(
                            if (trip.isArchived) R.string.trip_unarchive else R.string.trip_archive
                        )
                    )
                }
                TextButton(onClick = onDelete) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            }
            if (exportStatus != null) {
                Text(
                    text = exportStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun TimelineCard(event: TimelineEvent) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(event.kind.labelRes()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            event.subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            val meta = buildList {
                event.city?.let { add(stringResource(it.labelRes())) }
                event.transportMode?.let { add(stringResource(it.labelRes())) }
                add(
                    event.timestampMillis?.let { formatTimestamp(it) }
                        ?: stringResource(R.string.trip_undated)
                )
            }.joinToString(" • ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun FlightCard(flight: FlightSegmentEntity, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${flight.departureAirport} → ${flight.arrivalAirport}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            val carrier = listOfNotNull(flight.airline, flight.flightNumber).joinToString(" ")
            if (carrier.isNotBlank()) {
                Text(carrier, style = MaterialTheme.typography.bodyMedium)
            }
            flight.departureAtMillis?.let {
                Text(
                    text = "${stringResource(R.string.flight_dep_time)}: ${formatTimestamp(it)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            flight.arrivalAtMillis?.let {
                Text(
                    text = "${stringResource(R.string.flight_arr_time)}: ${formatTimestamp(it)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) }
        }
    }
}

@Composable
private fun StayCard(stay: StayEntity, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${stay.propertyName} (${stringResource(stay.city.labelRes())})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            stay.address?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            stay.checkInMillis?.let {
                Text(
                    text = "${stringResource(R.string.timeline_check_in)}: ${formatTimestamp(it)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            stay.checkOutMillis?.let {
                Text(
                    text = "${stringResource(R.string.timeline_check_out)}: ${formatTimestamp(it)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) }
        }
    }
}

@Composable
private fun TransferCard(transfer: TransferEntity, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${transfer.fromLocation} → ${transfer.toLocation}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(transfer.mode.labelRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            transfer.departureAtMillis?.let {
                Text(formatTimestamp(it), style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onDelete) { Text(stringResource(R.string.delete)) }
        }
    }
}

@Composable
private fun NewTripDialog(
    onDismiss: () -> Unit,
    onCreate: (String, TripType, ArrivalOrder, String?, String?) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(TripType.UMRAH) }
    var order by rememberSaveable { mutableStateOf(ArrivalOrder.MAKKAH_FIRST) }
    var startDate by rememberSaveable { mutableStateOf("") }
    var endDate by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.trip_new)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text(stringResource(R.string.trip_name_label)) },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TripType.entries.forEach { item ->
                        FilterChip(
                            selected = type == item,
                            onClick = { type = item },
                            label = { Text(stringResource(item.labelRes())) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArrivalOrder.entries.forEach { item ->
                        FilterChip(
                            selected = order == item,
                            onClick = { order = item },
                            label = { Text(stringResource(item.labelRes())) }
                        )
                    }
                }
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it.take(10) },
                    label = { Text(stringResource(R.string.trip_start_date_hint)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = endDate,
                    onValueChange = { endDate = it.take(10) },
                    label = { Text(stringResource(R.string.trip_end_date_hint)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(title.trim(), type, order, startDate, endDate) },
                enabled = title.isNotBlank()
            ) { Text(stringResource(R.string.add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun AddFlightDialog(
    onDismiss: () -> Unit,
    onAdd: (String?, String?, String, String, Long?, Long?) -> Unit
) {
    var airline by rememberSaveable { mutableStateOf("") }
    var number by rememberSaveable { mutableStateOf("") }
    var dep by rememberSaveable { mutableStateOf("") }
    var arr by rememberSaveable { mutableStateOf("") }
    var depDate by rememberSaveable { mutableStateOf("") }
    var depTime by rememberSaveable { mutableStateOf("") }
    var arrDate by rememberSaveable { mutableStateOf("") }
    var arrTime by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.flight_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dep,
                    onValueChange = { dep = it.take(40) },
                    label = { Text(stringResource(R.string.flight_dep_airport)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = arr,
                    onValueChange = { arr = it.take(40) },
                    label = { Text(stringResource(R.string.flight_arr_airport)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = airline,
                    onValueChange = { airline = it.take(40) },
                    label = { Text(stringResource(R.string.flight_airline)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it.take(20) },
                    label = { Text(stringResource(R.string.flight_number)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = depDate,
                    onValueChange = { depDate = it.take(10) },
                    label = { Text(stringResource(R.string.flight_dep_date_hint)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = depTime,
                    onValueChange = { depTime = it.take(5) },
                    label = { Text(stringResource(R.string.time_hhmm_hint)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = arrDate,
                    onValueChange = { arrDate = it.take(10) },
                    label = { Text(stringResource(R.string.flight_arr_date_hint)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = arrTime,
                    onValueChange = { arrTime = it.take(5) },
                    label = { Text(stringResource(R.string.time_hhmm_hint)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAdd(
                        airline,
                        number,
                        dep,
                        arr,
                        parseDateTimeInput(depDate, depTime),
                        parseDateTimeInput(arrDate.ifBlank { depDate }, arrTime)
                    )
                },
                enabled = dep.isNotBlank() && arr.isNotBlank()
            ) { Text(stringResource(R.string.add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun AddStayDialog(
    onDismiss: () -> Unit,
    onAdd: (TripCity, String, String?, Long?, Long?) -> Unit
) {
    var city by rememberSaveable { mutableStateOf(TripCity.MAKKAH) }
    var name by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var checkInDate by rememberSaveable { mutableStateOf("") }
    var checkOutDate by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.stay_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TripCity.entries.forEach { item ->
                        FilterChip(
                            selected = city == item,
                            onClick = { city = item },
                            label = { Text(stringResource(item.labelRes())) }
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text(stringResource(R.string.stay_name)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it.take(80) },
                    label = { Text(stringResource(R.string.stay_address)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = checkInDate,
                    onValueChange = { checkInDate = it.take(10) },
                    label = { Text(stringResource(R.string.stay_checkin_hint)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = checkOutDate,
                    onValueChange = { checkOutDate = it.take(10) },
                    label = { Text(stringResource(R.string.stay_checkout_hint)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAdd(
                        city,
                        name,
                        address,
                        parseDateTimeInput(checkInDate, "15:00"),
                        parseDateTimeInput(checkOutDate, "12:00")
                    )
                },
                enabled = name.isNotBlank()
            ) { Text(stringResource(R.string.add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun AddTransferDialog(
    onDismiss: () -> Unit,
    onAdd: (TransportMode, String, String, Long?) -> Unit
) {
    var mode by rememberSaveable { mutableStateOf(TransportMode.HARAMAIN_TRAIN) }
    var from by rememberSaveable { mutableStateOf("") }
    var to by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf("") }
    var time by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.transfer_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TransportMode.entries.forEach { item ->
                        FilterChip(
                            selected = mode == item,
                            onClick = { mode = item },
                            label = { Text(stringResource(item.labelRes())) }
                        )
                    }
                }
                OutlinedTextField(
                    value = from,
                    onValueChange = { from = it.take(50) },
                    label = { Text(stringResource(R.string.transfer_from)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = to,
                    onValueChange = { to = it.take(50) },
                    label = { Text(stringResource(R.string.transfer_to)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it.take(10) },
                    label = { Text(stringResource(R.string.flight_dep_date_hint)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it.take(5) },
                    label = { Text(stringResource(R.string.time_hhmm_hint)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(mode, from, to, parseDateTimeInput(date, time)) },
                enabled = from.isNotBlank() && to.isNotBlank()
            ) { Text(stringResource(R.string.add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}
