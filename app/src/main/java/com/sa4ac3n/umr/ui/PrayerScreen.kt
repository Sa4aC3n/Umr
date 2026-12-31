package com.sa4ac3n.umr.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.icu.util.IslamicCalendar
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sa4ac3n.umr.R
import com.sa4ac3n.umr.prayer.AsrSchool
import com.sa4ac3n.umr.prayer.CalculationMethod
import com.sa4ac3n.umr.prayer.PrayerCalculator
import com.sa4ac3n.umr.prayer.presetPrayerCities
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt

@Composable
fun PrayerScreen(
    contentPadding: PaddingValues,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var selectedCityId by rememberSaveable { mutableStateOf(presetPrayerCities.first().id) }
    val city = remember(selectedCityId) {
        presetPrayerCities.firstOrNull { it.id == selectedCityId } ?: presetPrayerCities.first()
    }
    var method by rememberSaveable(city.id) { mutableStateOf(city.defaultMethod) }
    var asrSchool by rememberSaveable { mutableStateOf(AsrSchool.STANDARD) }

    // Evaluate the current calendar date in the selected city's own IANA timezone.
    val cityDate = remember(city.timeZoneId) {
        Calendar.getInstance(TimeZone.getTimeZone(city.timeZoneId))
    }
    val year = cityDate.get(Calendar.YEAR)
    val month = cityDate.get(Calendar.MONTH) + 1
    val day = cityDate.get(Calendar.DAY_OF_MONTH)
    val estimatedRamadan = remember(cityDate) {
        val hijri = IslamicCalendar().apply {
            calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            timeInMillis = cityDate.timeInMillis
        }
        hijri.get(android.icu.util.Calendar.MONTH) == IslamicCalendar.RAMADAN
    }
    var isRamadan by rememberSaveable(year, month, day) { mutableStateOf(estimatedRamadan) }

    val times = remember(city, year, month, day, method, asrSchool, isRamadan) {
        PrayerCalculator.calculateForCity(
            city = city,
            year = year,
            month = month,
            day = day,
            method = method,
            asrSchool = asrSchool,
            isRamadan = isRamadan
        )
    }
    val tzDisplay = remember(city.timeZoneId, times.utcOffsetHours) {
        "${PrayerCalculator.formatUtcOffset(times.utcOffsetHours)} (${city.timeZoneId})"
    }
    val qiblaBearing = remember(city) {
        PrayerCalculator.qiblaBearingDegrees(city.latitude, city.longitude)
    }
    val distanceKm = remember(city) {
        PrayerCalculator.distanceToKaabaKm(city.latitude, city.longitude).roundToInt()
    }

    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var hasCompassSensor by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sensorManager != null && rotationSensor != null) {
            hasCompassSensor = true
            val rotationMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    val deg = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                    azimuthDeg = deg
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { sensorManager.unregisterListener(listener) }
        } else {
            hasCompassSensor = false
            onDispose { }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (onBack != null) {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.action_back))
            }
        }
        Text(
            text = stringResource(R.string.prayer_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presetPrayerCities.forEach { preset ->
                FilterChip(
                    selected = preset.id == city.id,
                    onClick = { selectedCityId = preset.id },
                    label = { Text(stringResource(preset.nameRes)) }
                )
            }
        }
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CalculationMethod.entries.forEach { m ->
                FilterChip(
                    selected = method == m,
                    onClick = { method = m },
                    label = { Text(stringResource(m.labelRes)) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = asrSchool == AsrSchool.STANDARD,
                onClick = { asrSchool = AsrSchool.STANDARD },
                label = { Text(stringResource(R.string.prayer_asr_standard)) }
            )
            FilterChip(
                selected = asrSchool == AsrSchool.HANAFI,
                onClick = { asrSchool = AsrSchool.HANAFI },
                label = { Text(stringResource(R.string.prayer_asr_hanafi)) }
            )
        }
        if (method == CalculationMethod.UMM_AL_QURA) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.prayer_ramadan_toggle),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = stringResource(R.string.prayer_ramadan_sighting_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isRamadan,
                    onCheckedChange = { isRamadan = it }
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrayerRow(stringResource(R.string.prayer_fajr), PrayerCalculator.formatMinutes(times.fajrMinutes))
                PrayerRow(stringResource(R.string.prayer_sunrise), PrayerCalculator.formatMinutes(times.sunriseMinutes))
                PrayerRow(stringResource(R.string.prayer_dhuhr), PrayerCalculator.formatMinutes(times.dhuhrMinutes))
                PrayerRow(stringResource(R.string.prayer_asr), PrayerCalculator.formatMinutes(times.asrMinutes))
                PrayerRow(stringResource(R.string.prayer_maghrib), PrayerCalculator.formatMinutes(times.maghribMinutes))
                PrayerRow(stringResource(R.string.prayer_isha), PrayerCalculator.formatMinutes(times.ishaMinutes))
                val methodDetails = when (method) {
                    CalculationMethod.UMM_AL_QURA -> stringResource(
                        if (times.isRamadanRuleApplied) R.string.prayer_method_uaq_ramadan else R.string.prayer_method_uaq_regular
                    )
                    CalculationMethod.EGYPTIAN -> stringResource(R.string.prayer_method_egyptian_detail)
                    CalculationMethod.MWL -> stringResource(R.string.prayer_method_mwl_detail)
                    CalculationMethod.SE_ASIA -> stringResource(R.string.prayer_method_se_asia_detail)
                }
                Text(
                    text = stringResource(R.string.prayer_method_meta, methodDetails, tzDisplay),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.qibla_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                val relativeAngle = if (hasCompassSensor) {
                    ((qiblaBearing - azimuthDeg + 360.0) % 360.0).toFloat()
                } else {
                    qiblaBearing.toFloat()
                }
                QiblaDial(
                    pointerAngleDeg = relativeAngle,
                    primaryColor = MaterialTheme.colorScheme.primary,
                    accentColor = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = stringResource(
                        R.string.qibla_bearing_info,
                        qiblaBearing.roundToInt(),
                        distanceKm
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(
                        if (hasCompassSensor) R.string.qibla_compass_note else R.string.qibla_no_sensor_note
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PrayerRow(name: String, formattedTime: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = name, style = MaterialTheme.typography.titleMedium)
        Text(
            text = formattedTime,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun QiblaDial(
    pointerAngleDeg: Float,
    primaryColor: Color,
    accentColor: Color
) {
    Canvas(modifier = Modifier.size(164.dp)) {
        val radius = size.minDimension / 2f - 8.dp.toPx()
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = primaryColor.copy(alpha = 0.14f),
            radius = radius,
            center = center
        )
        drawCircle(
            color = primaryColor,
            radius = radius,
            center = center,
            style = Stroke(width = 3.dp.toPx())
        )
        rotate(degrees = pointerAngleDeg, pivot = center) {
            drawLine(
                color = accentColor,
                start = Offset(center.x, center.y + radius * 0.35f),
                end = Offset(center.x, center.y - radius * 0.78f),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = primaryColor,
                radius = 7.dp.toPx(),
                center = Offset(center.x, center.y - radius * 0.78f)
            )
        }
        drawCircle(color = primaryColor, radius = 5.dp.toPx(), center = center)
    }
}
