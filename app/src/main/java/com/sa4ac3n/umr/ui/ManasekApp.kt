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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private enum class AppDestination(val title: String, val shortLabel: String) {
    HOME("الرئيسية", "الرئيسية"),
    TRIP("رحلتي", "رحلتي"),
    RITUALS("المناسك", "المناسك"),
    MAPS("الخريطة", "الخريطة"),
    MORE("المزيد", "المزيد")
}

@Composable
fun ManasekApp() {
    var selectedDestination by remember { mutableStateOf(AppDestination.HOME) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    AppDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = selectedDestination == destination,
                            onClick = { selectedDestination = destination },
                            icon = {
                                Text(
                                    text = destination.shortLabel.take(1),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            label = { Text(destination.shortLabel) },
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
                    title = "رحلتي",
                    description = "اجمع تفاصيل الرحلة والطيران والفنادق والتنقلات في مكان واحد."
                )
                AppDestination.RITUALS -> PlaceholderScreen(
                    title = "دليل المناسك",
                    description = "خطوات الحج والعمرة والعدادات ستعمل محليًا دون الحاجة إلى اتصال."
                )
                AppDestination.MAPS -> PlaceholderScreen(
                    title = "الخرائط والخدمات",
                    description = "خرائط مكة والمشاعر والمدينة ومستويات الكثافة داخل التطبيق."
                )
                AppDestination.MORE -> PlaceholderScreen(
                    title = "المزيد من الخدمات",
                    description = "المكتبة الشرعية والمساعدة الرسمية والإعدادات."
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
                    text = "مناسك",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "رفيق رحلتك إلى الحرمين",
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
                        text = "م",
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
                    text = "رحلة مباركة",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "خطط لرحلتك، وتابع مناسكك، واحتفظ بدليلك معك حتى دون اتصال بالإنترنت.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Surface(
                    color = Color(0xFFFFE8B8),
                    shape = RoundedCornerShape(14.dp),
                    onClick = { onOpenDestination(AppDestination.TRIP) }
                ) {
                    Text(
                        text = "ابدأ إعداد رحلتك",
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 11.dp),
                        color = Color(0xFF473719),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Text(
            text = "رفيق المناسك",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FeatureCard(
                title = "دليل الحج والعمرة",
                description = "خطوات المناسك، المتابعة، وعدادا الطواف والسعي.",
                actionLabel = "استكشف المناسك",
                onClick = { onOpenDestination(AppDestination.RITUALS) }
            )
            FeatureCard(
                title = "الخرائط وحالة الحرمين",
                description = "خريطة داخل التطبيق وخدمات مكة والمدينة ومؤشرات الازدحام عند توفر مصدر موثوق.",
                actionLabel = "افتح الخريطة",
                onClick = { onOpenDestination(AppDestination.MAPS) }
            )
            FeatureCard(
                title = "تفاصيل رحلتك",
                description = "الطيران، الفنادق، التنقلات، وقائمة تجهيزات السفر.",
                actionLabel = "إدارة الرحلة",
                onClick = { onOpenDestination(AppDestination.TRIP) }
            )
        }

        Text(
            text = "التأسيس التقني — الوظائف قيد البناء",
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
private fun PlaceholderScreen(title: String, description: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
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
            text = "هذه شاشة داخلية مبدئية، وسيتم تنفيذ وظائفها في مراحل التطوير التالية.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
