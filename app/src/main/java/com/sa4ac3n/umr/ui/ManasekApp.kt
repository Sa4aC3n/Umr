package com.sa4ac3n.umr.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.sa4ac3n.umr.R
import com.sa4ac3n.umr.counter.CounterStore
import com.sa4ac3n.umr.counter.TOTAL_LAPS
import com.sa4ac3n.umr.guide.GuideStore
import com.sa4ac3n.umr.guide.umrahSteps
import com.sa4ac3n.umr.packing.PackingStore
import com.sa4ac3n.umr.packing.packingProgress
import com.sa4ac3n.umr.settings.AppSettings
import com.sa4ac3n.umr.settings.AppSettingsStore
import com.sa4ac3n.umr.trip.TripRepository
import com.sa4ac3n.umr.trip.TripWithDetails
import com.sa4ac3n.umr.trip.buildTripTimeline
import com.sa4ac3n.umr.trip.findNextTimelineEvent
import com.sa4ac3n.umr.trip.formatTimestamp
import com.sa4ac3n.umr.ui.theme.ManasekTheme

private enum class AppDestination(@StringRes val label: Int, val inBottomBar: Boolean = true) {
    HOME(R.string.nav_home),
    RITUALS(R.string.nav_rituals),
    MAPS(R.string.nav_maps),
    MEDIA(R.string.nav_media),
    MORE(R.string.nav_more),
    TRIP(R.string.trip_title, inBottomBar = false),
    PACKING(R.string.packing_title, inBottomBar = false)
}

@Composable
fun ManasekApp() {
    val context = LocalContext.current
    val settingsStore = remember { AppSettingsStore(context) }
    val settings by settingsStore.settings.collectAsState(initial = AppSettings())
    var selectedDestination by rememberSaveable { mutableStateOf(AppDestination.HOME) }
    var moreInitialSection by rememberSaveable { mutableStateOf(MoreSection.HUB) }

    // Back returns to the home screen before leaving the app.
    BackHandler(enabled = selectedDestination != AppDestination.HOME) {
        selectedDestination = AppDestination.HOME
    }

    val direction = if (booleanResource(R.bool.is_rtl)) LayoutDirection.Rtl else LayoutDirection.Ltr
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, settings.fontScale) {
        Density(baseDensity.density, baseDensity.fontScale * settings.fontScale)
    }

    ManasekTheme(highContrast = settings.highContrast) {
        CompositionLocalProvider(
            LocalLayoutDirection provides direction,
            LocalDensity provides scaledDensity
        ) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        AppDestination.entries.filter { it.inBottomBar }.forEach { destination ->
                            val label = stringResource(destination.label)
                            NavigationBarItem(
                                selected = selectedDestination == destination,
                                onClick = {
                                    if (destination == AppDestination.MORE) {
                                        moreInitialSection = MoreSection.HUB
                                    }
                                    selectedDestination = destination
                                },
                                icon = {
                                    Text(
                                        text = label.take(1),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                label = { Text(label) },
                                alwaysShowLabel = true
                            )
                        }
                    }
                }
            ) { innerPadding ->
                when (selectedDestination) {
                    AppDestination.HOME -> HomeDashboard(
                        contentPadding = innerPadding,
                        onOpenDestination = { selectedDestination = it },
                        onOpenMoreSection = { section ->
                            moreInitialSection = section
                            selectedDestination = AppDestination.MORE
                        }
                    )
                    AppDestination.TRIP -> TripsScreen(
                        contentPadding = innerPadding,
                        initialOpenPacking = false
                    )
                    AppDestination.PACKING -> TripsScreen(
                        contentPadding = innerPadding,
                        initialOpenPacking = true
                    )
                    AppDestination.RITUALS -> RitualsScreen(contentPadding = innerPadding)
                    AppDestination.MAPS -> MapsAndCrowdScreen(contentPadding = innerPadding)
                    AppDestination.MEDIA -> LiveScreen(contentPadding = innerPadding)
                    AppDestination.MORE -> MoreScreen(
                        contentPadding = innerPadding,
                        settings = settings,
                        settingsStore = settingsStore,
                        onOpenTrips = { selectedDestination = AppDestination.TRIP },
                        onOpenPacking = { selectedDestination = AppDestination.PACKING },
                        initialSection = moreInitialSection
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeDashboard(
    contentPadding: PaddingValues,
    onOpenDestination: (AppDestination) -> Unit,
    onOpenMoreSection: (MoreSection) -> Unit
) {
    val context = LocalContext.current
    val tripRepo = remember { TripRepository(context) }
    val packingStore = remember { PackingStore(context) }
    val guideStore = remember { GuideStore(context) }
    val counterStore = remember { CounterStore(context) }

    val activeTrip by tripRepo.activeTrip.collectAsState(initial = null)
    val packingItems by packingStore.items.collectAsState(initial = emptyList())
    val guideDone by guideStore.done.collectAsState(initial = emptySet())
    val counters by counterStore.snapshot.collectAsState(initial = null)

    val (packed, wanted) = remember(packingItems) { packingProgress(packingItems) }
    val guideCount = remember(guideDone) { umrahSteps.count { it.id in guideDone } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.home_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.logo_letter),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        ActiveTripHeroCard(
            activeTrip = activeTrip,
            onOpenTrips = { onOpenDestination(AppDestination.TRIP) }
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_progress_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.guide_progress, guideCount, umrahSteps.size),
                    style = MaterialTheme.typography.bodyMedium
                )
                if (wanted > 0) {
                    Text(
                        text = stringResource(R.string.packing_progress, packed, wanted),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                counters?.let { snap ->
                    if (snap.tawaf.completed > 0 || snap.sai.completed > 0) {
                        Text(
                            text = stringResource(
                                R.string.home_counters_summary,
                                snap.tawaf.completed,
                                TOTAL_LAPS,
                                snap.sai.completed,
                                TOTAL_LAPS
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.home_offline_badge),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = stringResource(R.string.home_section),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FeatureCard(
                title = stringResource(R.string.card_rituals_title),
                description = stringResource(R.string.card_rituals_body),
                actionLabel = stringResource(R.string.card_rituals_action),
                onClick = { onOpenDestination(AppDestination.RITUALS) }
            )
            FeatureCard(
                title = stringResource(R.string.card_trip_title),
                description = stringResource(R.string.card_trip_body),
                actionLabel = stringResource(R.string.card_trip_action),
                onClick = { onOpenDestination(AppDestination.TRIP) }
            )
            FeatureCard(
                title = stringResource(R.string.card_maps_title),
                description = stringResource(R.string.card_maps_body),
                actionLabel = stringResource(R.string.card_maps_action),
                onClick = { onOpenDestination(AppDestination.MAPS) }
            )
            FeatureCard(
                title = stringResource(R.string.card_live_title),
                description = stringResource(R.string.card_live_body),
                actionLabel = stringResource(R.string.card_live_action),
                onClick = { onOpenDestination(AppDestination.MEDIA) }
            )
            FeatureCard(
                title = stringResource(R.string.official_help_title),
                description = stringResource(R.string.more_official_desc),
                actionLabel = stringResource(R.string.card_official_action),
                onClick = { onOpenMoreSection(MoreSection.OFFICIAL_HELP) }
            )
            FeatureCard(
                title = stringResource(R.string.prayer_title),
                description = stringResource(R.string.more_prayer_desc),
                actionLabel = stringResource(R.string.card_prayer_action),
                onClick = { onOpenMoreSection(MoreSection.PRAYER_QIBLA) }
            )
        }

        Text(
            text = stringResource(R.string.home_status),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ActiveTripHeroCard(
    activeTrip: TripWithDetails?,
    onOpenTrips: () -> Unit
) {
    val nowMillis = remember { System.currentTimeMillis() }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (activeTrip == null) {
                Text(
                    text = stringResource(R.string.hero_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.hero_body),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Surface(
                    color = Color(0xFFFFE8B8),
                    shape = RoundedCornerShape(14.dp),
                    onClick = onOpenTrips
                ) {
                    Text(
                        text = stringResource(R.string.hero_action),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                        color = Color(0xFF473719),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                val nextEvent = remember(activeTrip, nowMillis) {
                    findNextTimelineEvent(buildTripTimeline(activeTrip), nowMillis)
                }
                Text(
                    text = stringResource(R.string.home_what_now_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFFFE8B8),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = activeTrip.trip.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${stringResource(activeTrip.trip.tripType.labelRes())} • ${stringResource(activeTrip.trip.arrivalOrder.labelRes())}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
                if (nextEvent != null) {
                    val timePart = nextEvent.timestampMillis?.let { " (${formatTimestamp(it)})" }.orEmpty()
                    Text(
                        text = "${stringResource(R.string.home_next_step)}: ${stringResource(nextEvent.kind.labelRes())} — ${nextEvent.title}$timePart",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                } else {
                    Text(
                        text = stringResource(R.string.home_add_trip_details),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
                Surface(
                    color = Color(0xFFFFE8B8),
                    shape = RoundedCornerShape(14.dp),
                    onClick = onOpenTrips
                ) {
                    Text(
                        text = stringResource(R.string.card_trip_action),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                        color = Color(0xFF473719),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureCard(
    title: String,
    description: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
