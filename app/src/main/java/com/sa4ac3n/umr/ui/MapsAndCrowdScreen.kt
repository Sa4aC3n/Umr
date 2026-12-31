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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sa4ac3n.umr.R
import com.sa4ac3n.umr.crowding.CrowdLevel
import com.sa4ac3n.umr.crowding.HaramSite
import com.sa4ac3n.umr.crowding.StatusKind
import com.sa4ac3n.umr.crowding.UnavailableCrowdRepository
import com.sa4ac3n.umr.crowding.ZoneCrowdSnapshot
import com.sa4ac3n.umr.crowding.resolveEffectiveStatus
import com.sa4ac3n.umr.maps.FoundationMapPackRepository
import com.sa4ac3n.umr.maps.LandmarkReference
import com.sa4ac3n.umr.maps.MapPackState
import com.sa4ac3n.umr.maps.MapRegion
import com.sa4ac3n.umr.maps.OfflineMapPack
import com.sa4ac3n.umr.trip.formatTimestamp

private enum class MapsTab(@StringRes val labelRes: Int) {
    CROWD(R.string.crowd_tab_title),
    MAP(R.string.map_tab_title)
}

@Composable
fun MapsAndCrowdScreen(contentPadding: PaddingValues) {
    var activeTab by rememberSaveable { mutableStateOf(MapsTab.CROWD) }
    var selectedSite by rememberSaveable { mutableStateOf(HaramSite.MAKKAH) }
    var selectedRegion by rememberSaveable { mutableStateOf<MapRegion?>(null) }

    val crowdRepo = remember { UnavailableCrowdRepository() }
    val mapRepo = remember { FoundationMapPackRepository() }
    val nowMillis = remember { System.currentTimeMillis() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.maps_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MapsTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }
        }

        when (activeTab) {
            MapsTab.CROWD -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = selectedSite == HaramSite.MAKKAH,
                            onClick = { selectedSite = HaramSite.MAKKAH },
                            label = { Text(stringResource(R.string.crowd_site_makkah)) }
                        )
                        FilterChip(
                            selected = selectedSite == HaramSite.MADINAH,
                            onClick = { selectedSite = HaramSite.MADINAH },
                            label = { Text(stringResource(R.string.crowd_site_madinah)) }
                        )
                    }
                }
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.crowd_unavailable_banner_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.crowd_unavailable_banner_body),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                val snapshots = crowdRepo.zonesFor(selectedSite)
                items(snapshots, key = { it.zone.id }) { snapshot ->
                    CrowdZoneCard(snapshot = snapshot, nowMillis = nowMillis)
                }
            }

            MapsTab.MAP -> {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.map_provider_pending_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.map_provider_pending_body),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                item {
                    Text(
                        text = stringResource(R.string.map_packs_heading),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(mapRepo.listPacks(), key = { it.id }) { pack ->
                    MapPackCard(pack)
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.map_landmarks_heading),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedRegion == null,
                                onClick = { selectedRegion = null },
                                label = { Text(stringResource(R.string.cat_all)) }
                            )
                            MapRegion.entries.forEach { region ->
                                FilterChip(
                                    selected = selectedRegion == region,
                                    onClick = { selectedRegion = region },
                                    label = { Text(stringResource(region.labelRes)) }
                                )
                            }
                        }
                    }
                }
                items(mapRepo.listLandmarks(selectedRegion), key = { it.id }) { landmark ->
                    LandmarkCard(landmark)
                }
            }
        }
    }
}

@Composable
private fun CrowdZoneCard(snapshot: ZoneCrowdSnapshot, nowMillis: Long) {
    val effectiveKind = resolveEffectiveStatus(snapshot.status, nowMillis)
    val levelText = when (snapshot.status.crowdLevel) {
        CrowdLevel.LOW -> stringResource(R.string.crowd_level_low)
        CrowdLevel.MODERATE -> stringResource(R.string.crowd_level_moderate)
        CrowdLevel.HIGH -> stringResource(R.string.crowd_level_high)
        CrowdLevel.VERY_HIGH -> stringResource(R.string.crowd_level_very_high)
        null -> stringResource(R.string.crowd_level_unavailable)
    }
    // Never rely on color alone: pair visual color with explicit geometric symbol and text label.
    val (symbol, badgeBg, badgeFg) = when (snapshot.status.crowdLevel) {
        CrowdLevel.LOW -> Triple("●", Color(0xFFDDF3E4), Color(0xFF14532D))
        CrowdLevel.MODERATE -> Triple("▲", Color(0xFFFEF3C7), Color(0xFF78350F))
        CrowdLevel.HIGH -> Triple("◆", Color(0xFFFED7AA), Color(0xFF7C2D12))
        CrowdLevel.VERY_HIGH -> Triple("■", Color(0xFFFEE2E2), Color(0xFF7F1D1D))
        null -> Triple("—", Color(0xFFE8ECE9), Color(0xFF3F4943))
    }
    val statusKindLabel = when (effectiveKind) {
        StatusKind.LIVE -> stringResource(R.string.status_kind_live)
        StatusKind.ESTIMATED -> stringResource(R.string.status_kind_estimated)
        StatusKind.CACHED -> stringResource(R.string.status_kind_cached)
        StatusKind.UNAVAILABLE -> stringResource(R.string.status_kind_unavailable)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(snapshot.zone.nameRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(color = badgeBg, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = "$symbol $levelText",
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            snapshot.zone.scopeNoteRes?.let { noteRes ->
                Text(
                    text = stringResource(noteRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = "${stringResource(R.string.crowd_freshness_label)}: $statusKindLabel",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val observedText = snapshot.status.observedAtMillis?.let { formatTimestamp(it) }
                ?: stringResource(R.string.crowd_time_none)
            val fetchedText = snapshot.status.fetchedAtMillis?.let { formatTimestamp(it) }
                ?: stringResource(R.string.crowd_time_none)
            Text(
                text = stringResource(R.string.crowd_times_line, observedText, fetchedText),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${stringResource(R.string.crowd_source_label)}: ${snapshot.status.sourceUrl}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun MapPackCard(pack: OfflineMapPack) {
    val stateLabel = when (pack.state) {
        MapPackState.PROVIDER_PENDING -> stringResource(R.string.map_pack_pending)
        MapPackState.AVAILABLE -> stringResource(R.string.map_pack_available)
        MapPackState.DOWNLOADING -> stringResource(R.string.map_pack_downloading)
        MapPackState.DOWNLOADED -> stringResource(R.string.map_pack_downloaded)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(pack.nameRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(pack.region.labelRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = stateLabel,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun LandmarkCard(landmark: LandmarkReference) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${stringResource(landmark.region.labelRes)} • ${stringResource(landmark.category.labelRes)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = stringResource(landmark.nameRes),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(landmark.detailRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
