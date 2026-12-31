package com.sa4ac3n.umr.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sa4ac3n.umr.R
import com.sa4ac3n.umr.settings.AppSettings
import com.sa4ac3n.umr.settings.AppSettingsStore
import kotlinx.coroutines.launch

enum class MoreSection {
    HUB,
    OFFICIAL_HELP,
    PRAYER_QIBLA,
    LIBRARY_STATUS,
    SETTINGS
}

@Composable
fun MoreScreen(
    contentPadding: PaddingValues,
    settings: AppSettings,
    settingsStore: AppSettingsStore,
    onOpenTrips: () -> Unit,
    onOpenPacking: () -> Unit,
    initialSection: MoreSection = MoreSection.HUB
) {
    var section by rememberSaveable(initialSection) { mutableStateOf(initialSection) }

    BackHandler(enabled = section != MoreSection.HUB) {
        section = MoreSection.HUB
    }

    when (section) {
        MoreSection.HUB -> MoreHub(
            contentPadding = contentPadding,
            onOpenTrips = onOpenTrips,
            onOpenPacking = onOpenPacking,
            onSelectSection = { section = it }
        )
        MoreSection.OFFICIAL_HELP -> OfficialHelpScreen(
            contentPadding = contentPadding,
            onBack = { section = MoreSection.HUB }
        )
        MoreSection.PRAYER_QIBLA -> PrayerScreen(
            contentPadding = contentPadding,
            onBack = { section = MoreSection.HUB }
        )
        MoreSection.LIBRARY_STATUS -> LibraryGovernanceScreen(
            contentPadding = contentPadding,
            onBack = { section = MoreSection.HUB }
        )
        MoreSection.SETTINGS -> SettingsAndPrivacyScreen(
            contentPadding = contentPadding,
            settings = settings,
            settingsStore = settingsStore,
            onBack = { section = MoreSection.HUB }
        )
    }
}

@Composable
private fun MoreHub(
    contentPadding: PaddingValues,
    onOpenTrips: () -> Unit,
    onOpenPacking: () -> Unit,
    onSelectSection: (MoreSection) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.more_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        HubCard(
            title = stringResource(R.string.trip_title),
            description = stringResource(R.string.more_trips_desc),
            onClick = onOpenTrips
        )
        HubCard(
            title = stringResource(R.string.packing_title),
            description = stringResource(R.string.more_packing_desc),
            onClick = onOpenPacking
        )
        HubCard(
            title = stringResource(R.string.official_help_title),
            description = stringResource(R.string.more_official_desc),
            onClick = { onSelectSection(MoreSection.OFFICIAL_HELP) }
        )
        HubCard(
            title = stringResource(R.string.prayer_title),
            description = stringResource(R.string.more_prayer_desc),
            onClick = { onSelectSection(MoreSection.PRAYER_QIBLA) }
        )
        HubCard(
            title = stringResource(R.string.library_title),
            description = stringResource(R.string.more_library_desc),
            onClick = { onSelectSection(MoreSection.LIBRARY_STATUS) }
        )
        HubCard(
            title = stringResource(R.string.settings_title),
            description = stringResource(R.string.more_settings_desc),
            onClick = { onSelectSection(MoreSection.SETTINGS) }
        )
    }
}

@Composable
private fun HubCard(title: String, description: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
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
        }
    }
}

@Composable
private fun LibraryGovernanceScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
        Text(
            text = stringResource(R.string.library_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        GovernanceCard(
            title = stringResource(R.string.library_quran_title),
            body = stringResource(R.string.library_quran_status)
        )
        GovernanceCard(
            title = stringResource(R.string.library_hadith_title),
            body = stringResource(R.string.library_hadith_status)
        )
        GovernanceCard(
            title = stringResource(R.string.library_fiqh_title),
            body = stringResource(R.string.library_fiqh_status)
        )
    }
}

@Composable
private fun GovernanceCard(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsAndPrivacyScreen(
    contentPadding: PaddingValues,
    settings: AppSettings,
    settingsStore: AppSettingsStore,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val scales = listOf(
        1.0f to R.string.settings_font_normal,
        1.15f to R.string.settings_font_large,
        1.3f to R.string.settings_font_xlarge
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_font_scale),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    scales.forEach { (value, labelRes) ->
                        FilterChip(
                            selected = kotlin.math.abs(settings.fontScale - value) < 0.05f,
                            onClick = { scope.launch { settingsStore.setFontScale(value) } },
                            label = { Text(stringResource(labelRes)) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_high_contrast),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Switch(
                        checked = settings.highContrast,
                        onCheckedChange = { scope.launch { settingsStore.setHighContrast(it) } }
                    )
                }
            }
        }

        GovernanceCard(
            title = stringResource(R.string.settings_privacy_title),
            body = stringResource(R.string.settings_privacy_body)
        )
        GovernanceCard(
            title = stringResource(R.string.settings_offline_title),
            body = stringResource(R.string.settings_offline_body)
        )
        GovernanceCard(
            title = stringResource(R.string.settings_sources_title),
            body = stringResource(R.string.settings_sources_body)
        )
    }
}
