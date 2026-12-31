package com.sa4ac3n.umr.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.annotation.StringRes
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.stringResource
import com.sa4ac3n.umr.R
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private enum class AppDestination(@StringRes val label: Int, val inBottomBar: Boolean = true) {
    HOME(R.string.nav_home),
    RITUALS(R.string.nav_rituals),
    MAPS(R.string.nav_maps),
    MEDIA(R.string.nav_media),
    MORE(R.string.nav_more),
    TRIP(R.string.trip_title, inBottomBar = false)
}

@Composable
fun ManasekApp() {
    var selectedDestination by rememberSaveable { mutableStateOf(AppDestination.HOME) }

    val direction = if (booleanResource(R.bool.is_rtl)) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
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
                            onClick = { selectedDestination = destination },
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
                AppDestination.HOME -> HomeFoundation(
                    contentPadding = innerPadding,
                    onOpenDestination = { selectedDestination = it }
                )
                AppDestination.TRIP -> PlaceholderScreen(
                    title = stringResource(R.string.trip_title),
                    description = stringResource(R.string.trip_body),
                    contentPadding = innerPadding
                )
                AppDestination.RITUALS -> PlaceholderScreen(
                    title = stringResource(R.string.rituals_title),
                    description = stringResource(R.string.rituals_body),
                    contentPadding = innerPadding
                )
                AppDestination.MAPS -> PlaceholderScreen(
                    title = stringResource(R.string.maps_title),
                    description = stringResource(R.string.maps_body),
                    contentPadding = innerPadding
                )
                AppDestination.MEDIA -> LiveScreen(contentPadding = innerPadding)
                AppDestination.MORE -> PlaceholderScreen(
                    title = stringResource(R.string.more_title),
                    description = stringResource(R.string.more_body),
                    contentPadding = innerPadding
                )
            }
        }
    }
}

@Composable
private fun HomeFoundation(
    contentPadding: PaddingValues,
    onOpenDestination: (AppDestination) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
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
                color = Color(0xFFE8F0E9),
                modifier = Modifier.size(54.dp)
            ) {
                androidx.compose.foundation.layout.Box(
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.logo_letter),
                        color = Color(0xFF176B52),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF176B52))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
                    onClick = { onOpenDestination(AppDestination.TRIP) }
                ) {
                    Text(
                        text = stringResource(R.string.hero_action),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                        color = Color(0xFF473719),
                        fontWeight = FontWeight.SemiBold
                    )
                }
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
                title = stringResource(R.string.card_live_title),
                description = stringResource(R.string.card_live_body),
                actionLabel = stringResource(R.string.card_live_action),
                onClick = { onOpenDestination(AppDestination.MEDIA) }
            )
            FeatureCard(
                title = stringResource(R.string.card_rituals_title),
                description = stringResource(R.string.card_rituals_body),
                actionLabel = stringResource(R.string.card_rituals_action),
                onClick = { onOpenDestination(AppDestination.RITUALS) }
            )
            FeatureCard(
                title = stringResource(R.string.card_maps_title),
                description = stringResource(R.string.card_maps_body),
                actionLabel = stringResource(R.string.card_maps_action),
                onClick = { onOpenDestination(AppDestination.MAPS) }
            )
            FeatureCard(
                title = stringResource(R.string.card_trip_title),
                description = stringResource(R.string.card_trip_body),
                actionLabel = stringResource(R.string.card_trip_action),
                onClick = { onOpenDestination(AppDestination.TRIP) }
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

@Composable
private fun PlaceholderScreen(title: String, description: String, contentPadding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Text(
                text = description,
                modifier = Modifier.padding(20.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = stringResource(R.string.placeholder_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
